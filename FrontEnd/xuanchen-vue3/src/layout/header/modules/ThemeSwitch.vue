<template>
  <a-dropdown :trigger="['click']" placement="bottomRight">
    <span class="theme-switch" title="主题外观">
      <BgColorsOutlined class="icon" />
    </span>
    <template #overlay>
      <a-menu :selected-keys="[settingsStore.themeKey]" @click="handleSelect">
        <a-menu-item-group title="浅色">
          <a-menu-item v-for="t in lightThemes" :key="t.key">
            <div class="theme-option">
              <span class="swatch" :style="{ background: previewColor(t) }">
                <CheckOutlined v-if="t.key === settingsStore.themeKey" class="check" />
              </span>
              <span>{{ t.name }}</span>
            </div>
          </a-menu-item>
        </a-menu-item-group>
        <a-menu-item-group title="暗色">
          <a-menu-item v-for="t in darkThemes" :key="t.key">
            <div class="theme-option">
              <span class="swatch" :style="{ background: previewColor(t) }">
                <CheckOutlined v-if="t.key === settingsStore.themeKey" class="check" />
              </span>
              <span>{{ t.name }}</span>
            </div>
          </a-menu-item>
        </a-menu-item-group>
      </a-menu>
    </template>
  </a-dropdown>
</template>

<script lang="ts" setup>
import { BgColorsOutlined, CheckOutlined } from '@ant-design/icons-vue';
import { computed } from 'vue';
import { message } from 'ant-design-vue';
import { useAuthStore, useSettingsStore } from '@/stores';
import { THEMES, XC_VAR_PRIMARY, type XcTheme } from '@/themes';
import { saveTheme } from '@/views/auth/auth/auth.api';

const settingsStore = useSettingsStore();
const authStore = useAuthStore();

/** 按"浅色/暗色"分组渲染：8 套主题平铺过长，分组后扫读更快 */
const lightThemes = computed(() => THEMES.filter((t) => !t.dark));
const darkThemes = computed(() => THEMES.filter((t) => t.dark));

/** 色卡预览色：统一读主题注册表的 --xc-primary 值，新增主题无需改这里 */
const previewColor = (t: XcTheme) => t.cssVars[XC_VAR_PRIMARY];

/**
 * 切换主题：本地立即生效（乐观更新），已登录时异步保存到账号。
 * 保存失败不回滚本地选择（localStorage 仍生效），下次登录会回到服务端记录的主题。
 */
const handleSelect = ({ key }: { key: string }) => {
  settingsStore.setTheme(key);
  if (!authStore.isLoggedIn) return;
  void saveTheme(key).catch(() => {
    message.warning('主题已在本机生效，但保存到账号失败，下次登录可能恢复旧主题');
  });
};
</script>

<style scoped>
.theme-switch {
  display: inline-flex;
  align-items: center;
  cursor: pointer;
}

.icon {
  font-size: 20px;
  color: #8c8c8c;
  transition: color 0.3s;
}

.theme-switch:hover .icon {
  color: var(--xc-primary);
}

.theme-option {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 110px;
}

.swatch {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  flex-shrink: 0;
  border: 1px solid rgb(0 0 0 / 15%);
}

.check {
  color: #fff;
  font-size: 11px;
}
</style>
