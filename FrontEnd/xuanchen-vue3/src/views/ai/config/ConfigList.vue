<template>
  <div class="aiconfig-page">
    <a-alert type="info" show-icon message="这里的配置会覆盖 application-ai.yml，保存后立即生效，无需重启。"
      description="未保存过的配置项继续读取 application-ai.yml；模型清单改动会重建模型实例，正在进行的对话不受影响。" />

    <div class="source-bar">
      <span>当前来源：</span>
      <a-tag :color="sources.models === 'db' ? 'blue' : '#8c8c8c'">
        模型清单 {{ sources.models === 'db' ? '页面配置' : '配置文件' }}
      </a-tag>
      <a-tag :color="sources['rag.maxResults'] === 'db' ? 'blue' : '#8c8c8c'">
        检索参数 {{ sources['rag.maxResults'] === 'db' ? '页面配置' : '配置文件' }}
      </a-tag>
      <a-tag :color="sources['webSearch.engines'] === 'db' ? 'blue' : '#8c8c8c'">
        联网搜索 {{ sources['webSearch.engines'] === 'db' ? '页面配置' : '配置文件' }}
      </a-tag>
      <a-tag :color="sources['gate.enabled'] === 'db' ? 'blue' : '#8c8c8c'">
        检索门禁 {{ sources['gate.enabled'] === 'db' ? '页面配置' : '配置文件' }}
      </a-tag>
    </div>

    <a-card size="small" title="对话模型清单" extra="第一项为默认模型；标识为用户可选值，模型名为 Ollama 模型名">
      <a-table :data-source="form.models" :columns="modelColumns"
        :row-key="(_record: AiModelDef, index: number) => String(index)" size="small" :pagination="false">
        <template #bodyCell="{ column, record, index }">
          <template v-if="column.dataIndex === 'id'">
            <a-input v-model:value="record.id" size="small" placeholder="如 gemma4" />
          </template>
          <template v-else-if="column.dataIndex === 'name'">
            <a-input v-model:value="record.name" size="small" placeholder="如 Gemma4 高质量" />
          </template>
          <template v-else-if="column.dataIndex === 'model'">
            <a-input v-model:value="record.model" size="small" placeholder="如 gemma4" />
          </template>
          <template v-else-if="column.dataIndex === 'temperature'">
            <a-input-number v-model:value="record.temperature" size="small" :min="0" :max="2" :step="0.1"
              :precision="1" placeholder="留空取全局" style="width: 120px" />
          </template>
          <template v-else-if="column.dataIndex === 'action'">
            <a @click="removeModel(index)">
              <DeleteOutlined /> 删除
            </a>
          </template>
        </template>
      </a-table>
      <a-button type="dashed" block style="margin-top: 12px" @click="addModel">
        <PlusOutlined /> 添加模型
      </a-button>
    </a-card>

    <a-card size="small" title="检索与分块参数">
      <a-form layout="inline" :model="form.rag">
        <a-form-item label="召回数量">
          <a-input-number v-model:value="form.rag.maxResults" :min="1" :max="50" style="width: 120px" />
          <span class="field-hint">条</span>
        </a-form-item>
        <a-form-item label="相似度阈值">
          <a-input-number v-model:value="form.rag.minScore" :min="0" :max="1" :step="0.05" :precision="2"
            style="width: 120px" />
        </a-form-item>
        <a-form-item label="分块大小">
          <a-input-number v-model:value="form.rag.chunkSize" :min="100" :max="8000" :step="100"
            style="width: 130px" />
          <span class="field-hint">字符</span>
        </a-form-item>
        <a-form-item label="分块重叠">
          <a-input-number v-model:value="form.rag.chunkOverlap" :min="0" :max="4000" :step="10"
            style="width: 120px" />
          <span class="field-hint">字符</span>
        </a-form-item>
      </a-form>
      <div class="field-note">分块参数改动只影响之后新建/重新解析的文档；已入库分块不变。</div>
    </a-card>

    <a-card size="small" title="联网搜索">
      <a-form layout="inline">
        <a-form-item label="启用总开关">
          <a-switch v-model:checked="form.webSearch.enabled" />
          <span class="field-hint">关闭后用户在助手界面勾选「联网」也不会走网络</span>
        </a-form-item>
      </a-form>
      <a-form layout="vertical">
        <a-form-item label="搜索引擎（按序轮询，回车添加）">
          <a-select v-model:value="form.webSearch.engines" mode="tags" style="width: 100%"
            placeholder="输入引擎名后回车，如 bing" :token-separators="[',']" />
        </a-form-item>
      </a-form>
    </a-card>

    <a-card size="small" title="检索门禁"
      extra="纯字符串运算、零外部依赖；域外问题直接拒答，不调用外部模型">
      <a-form layout="inline">
        <a-form-item label="启用门禁">
          <a-switch v-model:checked="form.gate.enabled" />
          <span class="field-hint">关闭后恢复纯向量检索，不拒答、不调序</span>
        </a-form-item>
        <a-form-item label="域外阈值">
          <a-input-number v-model:value="form.gate.minCoverage" :min="0" :max="1" :step="0.01" :precision="2"
            style="width: 110px" />
          <span class="field-hint">top1 覆盖率低于此值判为无相关内容（默认 0.10）</span>
        </a-form-item>
        <a-form-item label="精排权重">
          <a-input-number v-model:value="form.gate.sortWeight" :min="0" :max="1" :step="0.05" :precision="2"
            style="width: 110px" />
          <span class="field-hint">覆盖率参与排序的比重；0 = 不调序（默认 0.20）</span>
        </a-form-item>
      </a-form>
      <div class="field-note">
        覆盖率 = 问题字符 bigram 与命中块的交集占比。实测域内问题 ≥14%、域外问题 0%，故阈值 0.10 可清晰拒答。
        阈值调高更严格（可能误杀同义改写），调低更宽松。域外拒答后问答链路会提示「根据现有知识库无法回答」。
      </div>
    </a-card>

    <div class="action-bar">
      <a-popconfirm title="恢复后所有配置项重新读取 application-ai.yml，确定吗？" @confirm="doReset">
        <a-button :loading="saving">恢复默认</a-button>
      </a-popconfirm>
      <a-button type="primary" :loading="saving" @click="doSave">保存并立即生效</a-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { message } from 'ant-design-vue';
import { DeleteOutlined, PlusOutlined } from '@ant-design/icons-vue';

import {
  getAiConfigApi, resetAiConfigApi, saveAiConfigApi,
  type AiConfigVO, type AiModelDef,
} from './config.api';

const modelColumns = [
  { title: '标识', dataIndex: 'id', width: 160 },
  { title: '展示名', dataIndex: 'name' },
  { title: 'Ollama 模型名', dataIndex: 'model' },
  { title: '温度', dataIndex: 'temperature', width: 150 },
  { title: '操作', dataIndex: 'action', width: 90, align: 'center' as const },
];

const saving = ref(false);
const sources = ref<Record<string, string>>({});
const form = reactive<Omit<AiConfigVO, 'sources'>>({
  models: [],
  rag: { maxResults: 5, minScore: 0.6, chunkSize: 500, chunkOverlap: 50 },
  webSearch: { enabled: false, engines: [] },
  gate: { enabled: true, minCoverage: 0.10, sortWeight: 0.20 },
});

const load = async () => {
  try {
    const res = await getAiConfigApi();
    if (res.code !== 200 || !res.data) {
      message.error(res.msg || '加载 AI 配置失败');
      return;
    }
    form.models = (res.data.models ?? []).map((m) => ({ ...m }));
    Object.assign(form.rag, res.data.rag ?? {});
    Object.assign(form.webSearch, res.data.webSearch ?? {});
    Object.assign(form.gate, res.data.gate ?? {});
    sources.value = res.data.sources ?? {};
  } catch {
    message.error('加载 AI 配置失败');
  }
};

const addModel = () => {
  form.models.push({ id: '', name: '', model: '', temperature: null });
};

const removeModel = (index: number) => {
  form.models.splice(index, 1);
};

const validate = (): boolean => {
  if (!form.models.length) {
    message.warning('至少保留 1 个对话模型');
    return false;
  }
  for (const m of form.models) {
    if (!m.id?.trim() || !m.model?.trim()) {
      message.warning('模型的标识与 Ollama 模型名均不能为空');
      return false;
    }
  }
  if (form.webSearch.enabled && !form.webSearch.engines.length) {
    message.warning('启用联网搜索时至少配置 1 个搜索引擎');
    return false;
  }
  if (form.gate.minCoverage < 0 || form.gate.minCoverage > 1) {
    message.warning('域外阈值须为 0~1');
    return false;
  }
  if (form.gate.sortWeight < 0 || form.gate.sortWeight > 1) {
    message.warning('精排权重须为 0~1');
    return false;
  }
  return true;
};

const doSave = async () => {
  if (!validate()) return;
  saving.value = true;
  try {
    const res = await saveAiConfigApi({
      models: form.models.map((m) => ({ ...m })),
      rag: { ...form.rag },
      webSearch: { ...form.webSearch },
      gate: { ...form.gate },
    });
    if (res.code === 200) {
      message.success(res.msg || '已保存，立即生效');
      load();
    } else {
      message.error(res.msg || '保存失败');
    }
  } catch {
    message.error('保存失败');
  } finally {
    saving.value = false;
  }
};

const doReset = async () => {
  saving.value = true;
  try {
    const res = await resetAiConfigApi();
    if (res.code === 200) {
      message.success(res.msg || '已恢复默认配置');
      load();
    } else {
      message.error(res.msg || '恢复失败');
    }
  } catch {
    message.error('恢复失败');
  } finally {
    saving.value = false;
  }
};

onMounted(load);
</script>

<style lang="scss" scoped>
.aiconfig-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.source-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.field-hint {
  margin-left: 8px;
  color: #8c8c8c;
}

.field-note {
  margin-top: 8px;
  color: #8c8c8c;
  font-size: 12px;
}

.action-bar {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
