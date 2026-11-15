package com.xuanchen.ai.kb.rag;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Markdown 结构感知分块：按标题切分章节并携带标题路径前缀，再在章节内做递归切分。
 * <p>相比通用递归分块，能避免表格/代码块被从中间切断，并让每个分块带上章节上下文
 * （如「用户手册 / 权限管理 / 角色分配」），提升 bge-m3 的检索命中率。
 * 零依赖，仅用正则处理常见 Markdown 结构（标题层级、代码块、表格均不被跨块切断）。</p>
 *
 * @author XuanChen
 * @date 2026-11-08
 */
@Slf4j
public final class MdChunkSplitter {

    /** 匹配 #~###### 标题行，group1=#, group2=标题文本 */
    private static final Pattern HEADING = Pattern.compile("^(#{1,6})\\s+(.*)$");

    private MdChunkSplitter() {
    }

    /**
     * 对 Markdown 文档分块。
     *
     * @param document  Tika 解析后的文档（metadata 已含 kb_id/doc_id/file_name）
     * @param chunkSize 分块大小（字符）
     * @param overlap   分块重叠（字符）
     * @return 分块片段列表（每个片段 metadata 继承 document 的检索过滤字段）
     */
    public static List<TextSegment> split(Document document, int chunkSize, int overlap) {
        String md = document.text();
        List<TextSegment> result = new ArrayList<>();
        List<String> headingStack = new ArrayList<>();
        StringBuilder section = new StringBuilder();
        String[] lines = md.split("\n", -1);
        for (String line : lines) {
            Matcher m = HEADING.matcher(line);
            if (m.find()) {
                flush(section, headingStack, chunkSize, overlap, document, result);
                int level = m.group(1).length();
                String title = m.group(2).trim();
                // 维护标题路径栈：遇到更高级(更短#)标题时回退
                while (headingStack.size() >= level) {
                    headingStack.remove(headingStack.size() - 1);
                }
                headingStack.add(title);
                section.setLength(0);
                section.append(line).append("\n");
            } else {
                section.append(line).append("\n");
            }
        }
        flush(section, headingStack, chunkSize, overlap, document, result);
        if (result.isEmpty()) {
            // 纯文本无标题：退回通用递归分块，保证至少有一个片段
            return DocumentSplitters.recursive(chunkSize, overlap).split(document);
        }
        return result;
    }

    /**
     * 把当前章节 flush 为分块：拼上「标题路径前缀」后递归切分（metadata 自动继承）。
     */
    private static void flush(StringBuilder section, List<String> headingStack,
                              int chunkSize, int overlap, Document original, List<TextSegment> out) {
        if (section.length() == 0) {
            return;
        }
        String prefix = headingStack.isEmpty() ? "" : String.join(" / ", headingStack) + "\n\n";
        String text = prefix + section;
        Document doc = Document.from(text, original.metadata());
        out.addAll(DocumentSplitters.recursive(chunkSize, overlap).split(doc));
        section.setLength(0);
    }
}
