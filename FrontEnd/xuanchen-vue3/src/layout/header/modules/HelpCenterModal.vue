<template>
  <a-modal v-model:open="visible" title="帮助中心" :width="640" :footer="null">
    <div class="help-section-title">源码仓库</div>
    <div class="help-list">
      <div class="help-item">
        <div class="help-item-main">
          <LinkOutlined class="help-icon" />
          <div class="help-item-text">
            <div class="help-item-label">Gitee</div>
            <a :href="PROJECT_LINKS.gitee" target="_blank" rel="noopener noreferrer">{{ PROJECT_LINKS.gitee }}</a>
          </div>
        </div>
        <a-button type="link" :href="PROJECT_LINKS.gitee" target="_blank" rel="noopener noreferrer">访问</a-button>
      </div>
      <div class="help-item">
        <div class="help-item-main">
          <GithubOutlined class="help-icon" />
          <div class="help-item-text">
            <div class="help-item-label">GitHub</div>
            <a :href="PROJECT_LINKS.github" target="_blank" rel="noopener noreferrer">{{ PROJECT_LINKS.github }}</a>
          </div>
        </div>
        <a-button type="link" :href="PROJECT_LINKS.github" target="_blank" rel="noopener noreferrer">访问</a-button>
      </div>
      <div class="help-item">
        <div class="help-item-main">
          <CodeOutlined class="help-icon" />
          <div class="help-item-text">
            <div class="help-item-label">AtomGit</div>
            <a :href="PROJECT_LINKS.atomgit" target="_blank" rel="noopener noreferrer">{{ PROJECT_LINKS.atomgit }}</a>
          </div>
        </div>
        <a-button type="link" :href="PROJECT_LINKS.atomgit" target="_blank" rel="noopener noreferrer">访问</a-button>
      </div>
    </div>

    <div class="help-section-title section-gap">相关链接</div>
    <div class="help-list">
      <div class="help-item">
        <div class="help-item-main">
          <GlobalOutlined class="help-icon" />
          <div class="help-item-text">
            <div class="help-item-label">官网</div>
            <a v-if="PROJECT_LINKS.officialSite" :href="PROJECT_LINKS.officialSite" target="_blank" rel="noopener noreferrer">{{ PROJECT_LINKS.officialSite }}</a>
            <div v-else class="help-item-value">待补充</div>
          </div>
        </div>
        <a-button v-if="PROJECT_LINKS.officialSite" type="link" :href="PROJECT_LINKS.officialSite" target="_blank" rel="noopener noreferrer">访问</a-button>
      </div>
      <div class="help-item">
        <div class="help-item-main">
          <BookOutlined class="help-icon" />
          <div class="help-item-text">
            <div class="help-item-label">博客</div>
            <a v-if="PROJECT_LINKS.blog" :href="PROJECT_LINKS.blog" target="_blank" rel="noopener noreferrer">{{ PROJECT_LINKS.blog }}</a>
            <div v-else class="help-item-value">待补充</div>
          </div>
        </div>
        <a-button v-if="PROJECT_LINKS.blog" type="link" :href="PROJECT_LINKS.blog" target="_blank" rel="noopener noreferrer">访问</a-button>
      </div>
    </div>

    <div class="help-section-title section-gap">联系我们</div>
    <div class="help-list">
      <div class="help-item">
        <div class="help-item-main">
          <WechatOutlined class="help-icon" />
          <div class="help-item-text">
            <div class="help-item-label">微信号加好友</div>
            <div class="help-item-value">{{ PROJECT_CONTACT.wechat || '待补充' }}</div>
          </div>
        </div>
      </div>
    </div>

    <div v-if="PROJECT_CONTACT.wechatQr" class="qr-row">
      <div class="qr-block">
        <div class="help-item-label">二维码加好友</div>
        <img :src="PROJECT_CONTACT.wechatQr" alt="二维码加好友" class="qr-image" />
      </div>
    </div>
  </a-modal>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { BookOutlined, CodeOutlined, GithubOutlined, GlobalOutlined, LinkOutlined, WechatOutlined } from '@ant-design/icons-vue';
/** 本页独立配置：头像下拉帮助中心。修改地址只影响本页，不与其他入口共用。 */
const PROJECT_LINKS = {
  gitee: 'https://gitee.com/lie_ying/xuanchen-monolithic',
  github: 'https://github.com/yingzhenchangkong/XuanChen-Monolithic',
  atomgit: 'https://gitcode.com/lie_ying/XuanChen-Monolithic.git',
  // 预留：填入网址后显示可点击链接，留空显示「待补充」
  officialSite: '',
  blog: '',
} as const;

const PROJECT_CONTACT = {
  wechat: 'XC-XuanChen',
  // 微信好友二维码，用 BASE_URL 兼容部署子路径
  wechatQr: `${import.meta.env.BASE_URL}images/wechat-qr.png`,
} as const;

const visible = ref(false);

const show = () => {
  visible.value = true;
};

defineExpose({
  show,
});
</script>

<style scoped>
.help-section-title {
  font-weight: 500;
  margin: 2px 0 10px;
}

.section-gap {
  margin-top: 18px;
}

.help-list {
  border-top: 1px solid rgba(127, 127, 127, 0.18);
}

.help-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 2px;
  border-bottom: 1px solid rgba(127, 127, 127, 0.18);
}

.help-item-main {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.help-icon {
  font-size: 16px;
}

.help-item-text {
  min-width: 0;
}

.help-item-label {
  font-weight: 500;
  line-height: 1.5;
}

.help-item-text a {
  word-break: break-all;
}

.help-item-value {
  opacity: 0.75;
  line-height: 1.5;
}

.qr-row {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  margin-top: 16px;
}

.qr-block {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.qr-image {
  width: 120px;
  height: 120px;
  object-fit: contain;
  border: 1px solid rgba(127, 127, 127, 0.18);
}
</style>
