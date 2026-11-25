<template>
  <div class="open-docs">
    <a-card title="开放接口文档" size="small">
      <template #extra>
        <a-button size="small" @click="loadDocs">
          <template #icon>
            <ReloadOutlined />
          </template>刷新
        </a-button>
      </template>

      <a-alert type="info" show-icon class="doc-tip"
        message="以下接口均已发布，站内可直接调用；外部系统请通过「接入方管理」申请 appKey 并按下方签名规则调用。" />

      <a-collapse class="doc-collapse">
        <a-collapse-panel key="call" header="调用方式与签名算法">
          <div class="doc-block">
            <p><b>接口地址：</b><code>GET/POST {origin}/open/api/{接口编码}</code>（入参走 query 或表单）</p>
            <p><b>方式一（接口密钥）：</b>接口配置了访问密钥时，携带请求头 <code>X-Api-Key: {apiKey}</code> 或参数 <code>apiKey</code>。</p>
            <p><b>方式二（接入方签名，推荐）：</b>携带以下请求头：</p>
            <ul>
              <li><code>X-App-Key</code>：接入方应用Key</li>
              <li><code>X-Timestamp</code>：毫秒级时间戳（与服务器偏差不超过 5 分钟）</li>
              <li><code>X-Nonce</code>：随机串（64 位内字母数字-_，5 分钟内不可重复）</li>
              <li><code>X-Sign</code>：HMAC-SHA256(appSecret, appKey + timestamp + nonce) 的十六进制小写</li>
            </ul>
            <p>应用级限流与接口授权在「接入方管理」中配置；调用记录（含 appKey）见「接口日志」。</p>
          </div>
          <pre class="doc-pre">const crypto = require('crypto');
const appKey = 'xc0123456789abcdef';
const appSecret = '你的appSecret';
const timestamp = Date.now().toString();
const nonce = crypto.randomBytes(8).toString('hex');
const sign = crypto.createHmac('sha256', appSecret)
  .update(appKey + timestamp + nonce)
  .digest('hex');

fetch(`${origin}/open/api/weather_query?city=beijing`, {
  headers: {
    'X-App-Key': appKey,
    'X-Timestamp': timestamp,
    'X-Nonce': nonce,
    'X-Sign': sign,
  },
});</pre>
        </a-collapse-panel>
        <a-collapse-panel key="sdk" header="多语言调用示例（appKey 签名）">
          <a-tabs v-model:activeKey="sdkLang">
            <a-tab-pane key="curl" tab="cURL">
              <pre class="doc-pre"># SIGN=$(printf '%s' "$APP_KEY$TS$NONCE" | openssl dgst -sha256 -hmac "$APP_SECRET" | awk '{print $2}')
curl -H "X-App-Key: $APP_KEY" -H "X-Timestamp: $TS" \
     -H "X-Nonce: $NONCE" -H "X-Sign: $SIGN" \
     "{origin}/open/api/weather_query?city=beijing"</pre>
            </a-tab-pane>
            <a-tab-pane key="java" tab="Java">
              <pre class="doc-pre">String ts = String.valueOf(System.currentTimeMillis());
String nonce = UUID.randomUUID().toString().replace("-", "");
Mac mac = Mac.getInstance("HmacSHA256");
mac.init(new SecretKeySpec(appSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
String sign = HexFormat.of().formatHex(
        mac.doFinal((appKey + ts + nonce).getBytes(StandardCharsets.UTF_8)));

HttpRequest req = HttpRequest.newBuilder(URI.create(origin + "/open/api/weather_query?city=beijing"))
        .header("X-App-Key", appKey).header("X-Timestamp", ts)
        .header("X-Nonce", nonce).header("X-Sign", sign).GET().build();</pre>
            </a-tab-pane>
            <a-tab-pane key="python" tab="Python">
              <pre class="doc-pre">import hmac, hashlib, time, uuid, requests

ts = str(int(time.time() * 1000))
nonce = uuid.uuid4().hex
sign = hmac.new(app_secret.encode(), (app_key + ts + nonce).encode(), hashlib.sha256).hexdigest()
r = requests.get(f"{origin}/open/api/weather_query", params={"city": "beijing"},
                 headers={"X-App-Key": app_key, "X-Timestamp": ts,
                          "X-Nonce": nonce, "X-Sign": sign})</pre>
            </a-tab-pane>
            <a-tab-pane key="go" tab="Go">
              <pre class="doc-pre">ts := strconv.FormatInt(time.Now().UnixMilli(), 10)
nonce := uuid.NewString()
mac := hmac.New(sha256.New, []byte(appSecret))
mac.Write([]byte(appKey + ts + nonce))
sign := hex.EncodeToString(mac.Sum(nil))

req, _ := http.NewRequest("GET", origin+"/open/api/weather_query?city=beijing", nil)
req.Header.Set("X-App-Key", appKey)
req.Header.Set("X-Timestamp", ts)
req.Header.Set("X-Nonce", nonce)
req.Header.Set("X-Sign", sign)</pre>
            </a-tab-pane>
          </a-tabs>
        </a-collapse-panel>
      </a-collapse>

      <a-table :data-source="docs" :columns="columns" row-key="id" size="small" :loading="loading"
        :pagination="false" class="doc-table">
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'apiCode'">
            <code>{{ (record as OpenDocRecord).apiCode }}</code>
          </template>
          <template v-else-if="column.key === 'auth'">
            <a-tag v-if="(record as OpenDocRecord).apiKey" color="orange">接口密钥</a-tag>
            <a-tag v-else class="xc-tag-primary">免鉴权 / 接入方签名</a-tag>
          </template>
          <template v-else-if="column.key === 'contract'">
            <a-tooltip v-if="(record as OpenDocRecord).responseSchema"
              :title="(record as OpenDocRecord).responseSchema" placement="topLeft">
              <a-tag color="purple">契约校验</a-tag>
            </a-tooltip>
            <a-tooltip v-if="(record as OpenDocRecord).maskFields"
              :title="'脱敏字段：' + (record as OpenDocRecord).maskFields" placement="topLeft">
              <a-tag color="cyan">脱敏</a-tag>
            </a-tooltip>
            <span v-if="!(record as OpenDocRecord).responseSchema && !(record as OpenDocRecord).maskFields"
              style="color:#999">-</span>
          </template>
        </template>
      </a-table>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { ReloadOutlined } from '@ant-design/icons-vue';

import { getDocsApi } from '../designer.api';
import type { OpenDocRecord } from '../designer.api';

const loading = ref(false);
const docs = ref<OpenDocRecord[]>([]);
const sdkLang = ref('curl');

const columns = [
  { title: '#', dataIndex: '', key: 'rowIndex', align: 'center' as const, width: 60,
    customRender: ({ index }: { index: number }) => index + 1 },
  { title: '接口编码', key: 'apiCode', align: 'left' as const, width: 220 },
  { title: '接口名称', dataIndex: 'apiName', align: 'left' as const, ellipsis: true },
  { title: '鉴权方式', key: 'auth', align: 'center' as const, width: 160 },
  { title: '返回契约', key: 'contract', align: 'center' as const, width: 170 },
  { title: '说明', dataIndex: 'remark', align: 'left' as const, ellipsis: true },
];

const loadDocs = async () => {
  loading.value = true;
  try {
    const res = await getDocsApi();
    if (res.code === 200 && res.data) {
      docs.value = res.data;
    } else {
      docs.value = [];
    }
  } finally {
    loading.value = false;
  }
};

onMounted(loadDocs);
</script>

<style scoped>
.open-docs {
  padding: 12px;
}

.doc-tip {
  margin-bottom: 12px;
}

/* 主色标签：antd 预设 blue 是固定色，不随主题切换，改用注册表桥接的主题变量 */
.xc-tag-primary {
  color: var(--xc-primary, #1677ff);
  background: var(--xc-primary-bg, #e6f4ff);
  border-color: var(--xc-primary, #1677ff);
}

.doc-collapse {
  margin-bottom: 12px;
}

.doc-block p {
  margin-bottom: 4px;
}

.doc-block ul {
  padding-left: 20px;
  margin: 4px 0 8px;
}

.doc-pre {
  background: var(--ant-color-fill-quaternary, #f6f6f6);
  border-radius: 6px;
  padding: 10px;
  font-size: 12px;
  overflow: auto;
  margin: 0;
}
</style>
