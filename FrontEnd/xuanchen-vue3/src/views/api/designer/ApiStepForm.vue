<template>
  <!-- SQL 查询步骤 -->
  <template v-if="step.type === 'sql'">
    <a-form-item label="数据源" class="step-field">
      <a-select v-model:value="step.datasource" placeholder="留空=主库" allowClear>
        <a-select-option value="" selected>主库</a-select-option>
        <a-select-option v-for="ds in datasourceList" :key="ds.id" :value="ds.id">
          {{ ds.dsName }} <span style="color:#999;font-size:12px">({{ ds.dsType }})</span>
        </a-select-option>
      </a-select>
    </a-form-item>
    <a-form-item label="SQL（仅允许 SELECT，:参数名 预编译占位）" class="step-field">
      <a-textarea v-model:value="step.sqlText" :rows="3"
        placeholder="SELECT id, user_name FROM md_person WHERE status = :st" />
    </a-form-item>
    <a-form-item :label="`参数（JSON 对象，值支持 ${exprHint} 取上下文）`" class="step-field">
      <a-textarea v-model:value="step.paramText" :rows="2" placeholder='{ "st": "{{params.status}}" }' />
    </a-form-item>
  </template>

  <!-- HTTP 拉取步骤 -->
  <template v-if="step.type === 'http'">
    <a-row :gutter="12">
      <a-col :span="16">
        <a-form-item label="URL" class="step-field">
          <a-input v-model:value="step.url" placeholder="https://api.example.com/data?city=xx" />
        </a-form-item>
      </a-col>
      <a-col :span="8">
        <a-form-item label="请求方法" class="step-field">
          <a-select v-model:value="step.method">
            <a-select-option value="GET">GET</a-select-option>
            <a-select-option value="POST">POST</a-select-option>
          </a-select>
        </a-form-item>
      </a-col>
    </a-row>
    <a-form-item label="请求头（JSON 对象，可空）" class="step-field">
      <a-textarea v-model:value="step.headerText" :rows="2" placeholder='{ "Authorization": "Bearer xxx" }' />
    </a-form-item>
    <a-form-item v-if="step.method === 'GET'" :label="`Query 参数（JSON 对象，可空，值支持 ${exprHint}）`" class="step-field">
      <a-textarea v-model:value="step.paramText" :rows="2" placeholder='{ "city": "北京" }' />
    </a-form-item>
    <a-form-item v-if="step.method === 'POST'" label="请求体（JSON 对象，可空）" class="step-field">
      <a-textarea v-model:value="step.bodyText" :rows="2" placeholder='{ "page": 1 }' />
    </a-form-item>
  </template>

  <!-- 字段映射步骤 -->
  <template v-if="step.type === 'map'">
    <a-form-item label="来源步骤名" class="step-field">
      <a-input v-model:value="step.mapSource" placeholder="如 query" />
    </a-form-item>
    <a-form-item label="字段映射（JSON 数组 [{from,to}]，from 支持多级路径）" class="step-field">
      <a-textarea v-model:value="step.fieldsText" :rows="2" placeholder='[{ "from": "user_name", "to": "userName" }]' />
    </a-form-item>
    <a-form-item label="保留来源全部字段">
      <a-switch v-model:checked="step.keepSource" size="small" />
    </a-form-item>
  </template>

  <!-- 采集落库步骤 -->
  <template v-if="step.type === 'save'">
    <a-form-item label="来源步骤名（其结果将逐条 JSON 落库到采集数据表）" class="step-field">
      <a-input v-model:value="step.saveSource" placeholder="如 query" />
    </a-form-item>
  </template>

  <!-- 库表直连采集步骤 -->
  <template v-if="step.type === 'collect'">
    <a-form-item label="来源步骤名（其结果对象/数组将批量写入目标表）" class="step-field">
      <a-input v-model:value="step.collectSource" placeholder="如 query" />
    </a-form-item>
    <a-form-item label="目标数据源" class="step-field">
      <a-select v-model:value="step.datasource" placeholder="留空=主库" allowClear>
        <a-select-option value="" selected>主库</a-select-option>
        <a-select-option v-for="ds in datasourceList" :key="ds.id" :value="ds.id">
          {{ ds.dsName }} <span style="color:#999;font-size:12px">({{ ds.dsType }})</span>
        </a-select-option>
      </a-select>
    </a-form-item>
    <a-form-item label="目标表名（列名取自来源首行字段）" class="step-field">
      <a-input v-model:value="step.collectTable" placeholder="如 st_device_metric" />
    </a-form-item>
    <a-row :gutter="12">
      <a-col :span="8">
        <a-form-item label="写入方式" class="step-field">
          <a-select v-model:value="step.collectMode">
            <a-select-option value="insert">insert（追加）</a-select-option>
            <a-select-option value="upsert">upsert（按主键更新）</a-select-option>
          </a-select>
        </a-form-item>
      </a-col>
      <a-col :span="16">
        <a-form-item label="主键列（upsert 必填，逗号分隔）" class="step-field">
          <a-input v-model:value="step.collectKeys" placeholder="如 id 或 device_code,metric_time" :disabled="step.collectMode !== 'upsert'" />
        </a-form-item>
      </a-col>
    </a-row>
  </template>

  <!-- 条件路由步骤 -->
  <template v-if="step.type === 'switch'">
    <a-form-item label="路由表达式（{{步骤名.路径}}，求值后转字符串与 when 等值比较）" class="step-field">
      <a-input v-model:value="step.switchExpr" placeholder="如 {{q.status}}" />
    </a-form-item>
    <a-form-item label="分支（JSON 数组，when 唯一、default 兜底；steps 为子步骤数组，可再嵌一层 switch）"
      class="step-field">
      <a-textarea v-model:value="step.switchCasesText" :rows="6"
        placeholder='[{"when":"0","steps":[{"type":"sql","name":"empty","config":{"sql":"SELECT 1"}},{"type":"http","name":"fallback","config":{"url":"https://api.example.com/backup","method":"GET"}}]},{"when":"default","steps":[{"type":"map","name":"pass","config":{"source":"query"}}]}]' />
    </a-form-item>
  </template>

  <!-- 子流程编排步骤 -->
  <template v-if="step.type === 'invoke'">
    <a-form-item label="目标接口编码（须已发布，嵌套上限 3 层）" class="step-field">
      <a-input v-model:value="step.invokeApiCode" placeholder="如 user_query" :maxlength="64" />
    </a-form-item>
    <a-form-item label="入参（JSON 对象，value 支持 {{路径}} 引用当前上下文）" class="step-field">
      <a-textarea v-model:value="step.invokeParamsText" :rows="3"
        placeholder='{ "city": "{{params.city}}", "pageNo": 1 }' />
    </a-form-item>
  </template>
</template>

<script setup lang="ts">
import type { ApiDatasourceRecord } from '../designer.api';

/** 步骤表单（按类型渲染配置项；直接编辑传入的草稿对象） */
defineProps<{ step: {
  type: 'sql' | 'http' | 'map' | 'save' | 'collect' | 'switch' | 'invoke';
  name: string;
  /** sql 步骤的数据源：空=主库；其他=外部数据源 id */
  datasource: string;
  sqlText: string;
  paramText: string;
  url: string;
  method: string;
  headerText: string;
  bodyText: string;
  mapSource: string;
  keepSource: boolean;
  fieldsText: string;
  saveSource: string;
  //collect（库表直连）
  collectSource: string;
  collectTable: string;
  collectMode: string;
  collectKeys: string;
  //switch（条件路由）
  switchExpr: string;
  switchCasesText: string;
  //invoke（子流程）
  invokeApiCode: string;
  invokeParamsText: string;
}; datasourceList: ApiDatasourceRecord[] }>();

/** 模板表达式提示文案（脚本常量，避免模板内嵌 {{ }} 提前闭合插值） */
const exprHint = '{{步骤名.路径}}';
</script>

<style scoped>
.step-field {
  margin-bottom: 8px;
}
</style>
