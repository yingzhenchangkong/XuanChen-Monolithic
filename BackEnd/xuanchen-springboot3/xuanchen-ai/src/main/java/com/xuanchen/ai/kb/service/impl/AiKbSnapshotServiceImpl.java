package com.xuanchen.ai.kb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.ai.kb.entity.AiDocument;
import com.xuanchen.ai.kb.entity.AiKb;
import com.xuanchen.ai.kb.entity.AiKbSnapshot;
import com.xuanchen.ai.kb.mapper.AiDocumentMapper;
import com.xuanchen.ai.kb.mapper.AiKbMapper;
import com.xuanchen.ai.kb.mapper.AiKbSnapshotMapper;
import com.xuanchen.ai.kb.rag.AiIngestService;
import com.xuanchen.ai.kb.service.IAiDocumentService;
import com.xuanchen.ai.kb.service.IAiKbSnapshotService;
import com.xuanchen.common.utils.JsonUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Service实现-->AI知识库快照。
 * <p>快照只存 KB 配置 + 文档清单（file_id 引用），不复制向量/文件；回滚 = 恢复配置 + 全量重建向量。</p>
 *
 * @author XuanChen
 * @date 2026-11-22
 */
@Service
@RequiredArgsConstructor
public class AiKbSnapshotServiceImpl extends ServiceImpl<AiKbSnapshotMapper, AiKbSnapshot>
        implements IAiKbSnapshotService {

    private final AiKbMapper kbMapper;
    private final AiDocumentMapper documentMapper;
    private final IAiDocumentService documentService;
    private final AiIngestService ingestService;

    @Override
    public IPage<AiKbSnapshot> listByKb(Page<AiKbSnapshot> page, String kbId) {
        return baseMapper.selectPage(page, new LambdaQueryWrapper<AiKbSnapshot>()
                .eq(AiKbSnapshot::getKbId, kbId)
                .orderByDesc(AiKbSnapshot::getCreateTime));
    }

    @Override
    public AiKbSnapshot create(String kbId, String snapshotName, String remark, String userName) {
        AiKb kb = kbMapper.selectById(kbId);
        if (kb == null) {
            throw new IllegalArgumentException("知识库不存在或已被删除");
        }
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("kbName", kb.getKbName());
        config.put("kbDesc", kb.getKbDesc());
        config.put("embedModel", kb.getEmbedModel());
        config.put("chunkSize", kb.getChunkSize());
        config.put("chunkOverlap", kb.getChunkOverlap());
        config.put("status", kb.getStatus());
        config.put("visibility", kb.getVisibility());

        List<AiDocument> docs = documentService.list(new LambdaQueryWrapper<AiDocument>()
                .eq(AiDocument::getKbId, kbId)
                .select(AiDocument::getId, AiDocument::getFileId, AiDocument::getFileName,
                        AiDocument::getFileType, AiDocument::getMd5));
        List<Map<String, Object>> docList = new ArrayList<>(docs.size());
        for (AiDocument d : docs) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("fileId", d.getFileId());
            item.put("fileName", d.getFileName());
            item.put("fileType", d.getFileType());
            item.put("md5", d.getMd5());
            docList.add(item);
        }

        AiKbSnapshot snapshot = new AiKbSnapshot();
        snapshot.setKbId(kbId);
        snapshot.setSnapshotName(snapshotName == null || snapshotName.isBlank()
                ? "快照 " + LocalDateTime.now() : snapshotName.trim());
        snapshot.setConfigJson(JsonUtils.toJson(config));
        snapshot.setDocJson(JsonUtils.toJson(docList));
        snapshot.setDocCount(docList.size());
        snapshot.setRemark(remark == null || remark.isBlank() ? null : remark.trim());
        snapshot.setCreateBy(userName);
        snapshot.setCreateTime(LocalDateTime.now());
        baseMapper.insert(snapshot);
        return snapshot;
    }

    @Override
    @SuppressWarnings("unchecked")
    public int rollback(String snapshotId, String userName) {
        AiKbSnapshot snapshot = baseMapper.selectById(snapshotId);
        if (snapshot == null) {
            throw new IllegalArgumentException("快照不存在");
        }
        String kbId = snapshot.getKbId();
        AiKb kb = kbMapper.selectById(kbId);
        if (kb == null) {
            throw new IllegalArgumentException("快照所属知识库不存在或已被删除");
        }

        // 1、恢复 KB 配置（显式 set 全字段，updateById 忽略 null 的坑要避开）
        Map<String, Object> config = JsonUtils.parseToMap(snapshot.getConfigJson());
        kb.setKbName(str(config.get("kbName")));
        kb.setKbDesc(str(config.get("kbDesc")));
        kb.setEmbedModel(str(config.get("embedModel")));
        kb.setChunkSize(num(config.get("chunkSize")));
        kb.setChunkOverlap(num(config.get("chunkOverlap")));
        kb.setStatus(num(config.get("status")));
        kb.setVisibility(num(config.get("visibility")));
        kb.setUpdateBy(userName);
        kb.setUpdateTime(LocalDateTime.now());
        kbMapper.updateById(kb);

        // 2、清掉该库现有全部文档向量（物理），再逻辑删现有文档行
        List<AiDocument> existing = documentService.list(
                new LambdaQueryWrapper<AiDocument>().eq(AiDocument::getKbId, kbId).select(AiDocument::getId));
        for (AiDocument doc : existing) {
            ingestService.removeVectors(doc.getId());
            documentService.removeById(doc.getId());
        }

        // 3、按快照文档清单重建文档行并异步重新解析（file_id 指向文件中心，原文件仍在）
        List<Map<String, Object>> docList = JsonUtils.fromJson(snapshot.getDocJson(), List.class);
        int rebuilt = 0;
        if (docList != null) {
            for (Map<String, Object> item : docList) {
                String fileId = str(item.get("fileId"));
                if (fileId.isEmpty()) {
                    continue;
                }
                AiDocument doc = new AiDocument();
                doc.setKbId(kbId);
                doc.setFileId(fileId);
                doc.setFileName(str(item.get("fileName")));
                doc.setFileType(str(item.get("fileType")));
                doc.setMd5(str(item.get("md5")));
                doc.setStatus("pending");
                doc.setChunkCount(0);
                doc.setCreateBy(userName);
                documentService.save(doc);
                ingestService.submitParse(doc.getId());
                rebuilt++;
            }
        }
        return rebuilt;
    }

    @Override
    public void removeSnapshot(String snapshotId) {
        baseMapper.deleteById(snapshotId);
    }

    @Override
    public long countByKb(String kbId) {
        return baseMapper.selectCount(new LambdaQueryWrapper<AiKbSnapshot>()
                .eq(AiKbSnapshot::getKbId, kbId));
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static Integer num(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof Number n) {
            return n.intValue();
        }
        try {
            return Integer.valueOf(String.valueOf(o));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
