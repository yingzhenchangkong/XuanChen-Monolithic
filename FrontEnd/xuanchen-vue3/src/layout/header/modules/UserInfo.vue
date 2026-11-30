<template>
  <a-dropdown :trigger="['click']">
    <a-avatar class="avatar" :size="28" :src="getImageView(avatarPath)">
      <template #icon>
        <UserOutlined />
      </template>
    </a-avatar>
    <template #overlay>
      <a-menu>
        <a-menu-item key="userCenter" @click="goUserCenter">
          <UserOutlined class="menu-icon" />用户中心
        </a-menu-item>
        <a-menu-item key="helpCenter" @click="openHelpCenter">
          <QuestionCircleOutlined class="menu-icon" />帮助中心
        </a-menu-item>
        <a-menu-item key="changePassword" @click="changePassword">
          <LockOutlined class="menu-icon" />修改密码
        </a-menu-item>
        <a-menu-item key="clearCache" @click="clearCache">
          <ClearOutlined class="menu-icon" />清除缓存
        </a-menu-item>
        <a-menu-item key="logout" @click="logout">
          <LogoutOutlined class="menu-icon" />退出登录
        </a-menu-item>
      </a-menu>
    </template>
  </a-dropdown>
  <ChangePassword ref="refChangePassword" />
  <HelpCenterModal ref="refHelpCenter" />
</template>

<script setup lang="ts">
import { ref, computed } from 'vue';
import router, { clearDynamicRoutes } from '@/router';
import { message } from 'ant-design-vue';
import { postAction } from '@/utils/httpAction';
import { useMenuStore, useAuthStore, useWebSocketStore, useTabsStore } from '@/stores';
import { getImageView } from '@/utils/ImageUtil';
import ChangePassword from './ChangePassword.vue';
import HelpCenterModal from './HelpCenterModal.vue';

// 响应式取值：用户中心更新头像（setUserInfo 整体替换）后这里自动刷新，不能 setup 取一次快照
const authStore = useAuthStore();
const tabsStore = useTabsStore();
const avatarPath = computed(() => authStore.getUserInfo()?.avatar);

const url = {
  logout: '/logout',
}

const refChangePassword = ref();
const refHelpCenter = ref();
const changePassword = () => {
  refChangePassword.value.show();
};
const openHelpCenter = () => {
  refHelpCenter.value.show();
};
const goUserCenter = () => {
  router.push({ name: 'userCenter' });
};

const clearCache = () => {
  // 只清本地 UI 缓存、不退出登录：token/userInfo 保留，WebSocket 不动。
  // 清空已打开页签与激活标记、菜单内存状态后置为“未加载”，随后整页重载——
  // 路由守卫会重新拉取授权菜单，各页面组件重建并重新请求数据
  tabsStore.clearTabsList();
  tabsStore.setActiveKey('');
  useMenuStore().setMenuList(undefined);
  message.success('清除缓存成功，页面即将刷新');
  setTimeout(() => window.location.reload(), 600);
};

const logout = async () => {
  try {
    const res = await postAction(url.logout);
    if (res.code === 200) {
      message.success('退出登录成功!');
    }
  } catch (error) {
    message.error('退出登录失败:' + error);
  } finally {
    useWebSocketStore().closeConnection();
    // 同步清空响应式会话状态（token/userInfo ref + 页签），否则守卫仍会读到内存中的旧凭据/旧页签
    authStore.clearAuth();
    // 先导航到静态登录页，再移除动态路由：在当前页面仍激活时 removeRoute 会让
    // RouterView 瞬间解析到空匹配并抛出 "No match for" 错误
    await router.push('/login');
    // 重置为"未加载"语义（undefined）而非空数组：空数组会被路由守卫误判为"菜单已加载"，
    // 导致下次登录不再拉取授权菜单；移除动态路由可避免浏览器后退访问旧会话页面
    useMenuStore().setMenuList(undefined);
    // 统一走 clearDynamicRoutes：删动态路由根的同时放回 '/' 占位路由（同名机制），
    // 避免后续任何对 '/' 的解析打 R0004 告警
    clearDynamicRoutes();
  }
};
</script>

<style scoped>
.avatar {
  cursor: pointer;
  /* antdv Avatar 默认靠 line-height 文本机制居中，SVG 图标按基线对齐会轻微偏心；
     改为 flex 几何居中保证图标在圆内绝对居中 */
  display: inline-flex;
  align-items: center;
  justify-content: center;
  line-height: 1;
}

.avatar :deep(.anticon) {
  font-size: 14px;
  line-height: 1;
}

/* 下拉菜单图标与文字的间距（图标由模板自动引入，scoped 属性会一起带上） */
.menu-icon {
  margin-right: 8px;
}
</style>