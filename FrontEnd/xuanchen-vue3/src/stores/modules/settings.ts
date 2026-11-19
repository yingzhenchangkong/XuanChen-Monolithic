import { defineStore } from 'pinia';
import { ref, watch } from 'vue';
import { DEFAULT_THEME_KEY, getThemeByKey } from '@/themes';

/**
 * 全局偏好设置 store。
 * 仅承载主题 key；未来紧凑模式、侧栏状态记忆等用户偏好也放这里。
 * 持久化：watch 手动写 localStorage（未登录/后端不可用时的兜底）；
 * 已登录时服务端 sys_account.theme 为准，登录/刷新/改密后由 auth store 调用 applyRemoteTheme 同步。
 */

const THEME_STORAGE_KEY = 'xc-theme';

const loadSavedThemeKey = (): string => {
  try {
    const saved = localStorage.getItem(THEME_STORAGE_KEY);
    // 恢复时校验：注册表里不存在的 key（如主题被移除/改名）一律回落默认
    if (saved && getThemeByKey(saved).key === saved) {
      return saved;
    }
  } catch {
    // localStorage 不可用（隐私模式等）时静默降级为默认主题
  }
  return DEFAULT_THEME_KEY;
};

export const useSettingsStore = defineStore('settings', () => {
  const themeKey = ref<string>(loadSavedThemeKey());

  const setTheme = (key: string) => {
    themeKey.value = getThemeByKey(key).key;
  };

  /**
   * 应用服务端下发的主题偏好（登录/刷新/改密返回的用户信息里携带）。
   * 只本地生效 + 写 localStorage 兜底，不回调服务端保存，避免形成回环请求。
   * 非法/空值一律忽略：部分接口只携带头像、改密标志等增量字段，不应重置用户主题。
   */
  const applyRemoteTheme = (key?: string | null) => {
    if (!key) return;
    const matched = getThemeByKey(key);
    if (matched.key === key && themeKey.value !== key) {
      themeKey.value = key;
    }
  };

  // 主题变化即持久化；try/catch 保证隐私模式下切换功能不受影响
  watch(themeKey, (value) => {
    try {
      localStorage.setItem(THEME_STORAGE_KEY, value);
    } catch {
      /* 忽略存储失败 */
    }
  });

  return { themeKey, setTheme, applyRemoteTheme };
});
