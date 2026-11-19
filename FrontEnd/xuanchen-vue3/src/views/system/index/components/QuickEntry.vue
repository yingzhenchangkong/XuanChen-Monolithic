<template>
  <a-card :bordered="false" title="快捷菜单">
    <template #extra>
      <a-button type="link" size="small" @click="openEdit">
        <EditOutlined />
        编辑
      </a-button>
    </template>
    <a-empty v-if="!entries.length" description="暂无快捷菜单，点击右上角“编辑”添加" :image-style="{ height: '48px' }" />
    <div v-else class="entry-grid">
      <div v-for="entry in entries" :key="entry.path" class="entry-item" @click="handleGo(entry.path)">
        <component :is="entry.icon" v-if="entry.icon" class="entry-icon" />
        <AppstoreOutlined v-else class="entry-icon" />
        <div class="entry-title" :title="entry.title">{{ entry.title }}</div>
      </div>
    </div>

    <!-- 编辑弹窗：按顶级菜单分组勾选 -->
    <XCModal v-model:open="editOpen" title="自定义快捷菜单" :width="640" ok-text="保存" cancel-text="取消" @ok="handleSave">
      <div class="edit-toolbar">
        <span :class="{ 'count-limit': checkedIds.length >= MAX_SHORTCUTS }">{{ checkedIds.length }} / {{ MAX_SHORTCUTS }}</span>
        <a-button type="link" size="small" :loading="saving" @click="handleReset">
          恢复默认
        </a-button>
      </div>
      <div class="edit-body">
        <a-empty v-if="!groups.length" description="当前角色未分配任何菜单" :image-style="{ height: '40px' }" />
        <!-- 全部分组共用一个 checkbox-group：多个独立 group 会互相覆盖 value -->
        <a-checkbox-group v-model:value="checkedIds" class="edit-group-wrap">
          <div v-for="group in groups" :key="group.title" class="edit-group">
            <div class="edit-group-title">{{ group.title }}</div>
            <div class="edit-checks">
              <a-checkbox
                v-for="item in group.items"
                :key="item.id"
                :value="item.id"
                :disabled="!checkedIds.includes(item.id) && checkedIds.length >= MAX_SHORTCUTS"
              >
                {{ item.title }}
              </a-checkbox>
            </div>
          </div>
        </a-checkbox-group>      </div>
    </XCModal>
  </a-card>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { message } from 'ant-design-vue';
import { useRouter } from 'vue-router';
import XCModal from '@/components/xuanchen/XCModal.vue';
import { useMenuStore } from '@/stores/modules/menu';
import { resolveMenuIcon } from '@/utils/menuIcons';
import { getUserShortcutsApi, saveUserShortcutsApi } from '../index.api';
import type { MenuRecord } from '@/types/api';

const MAX_SHORTCUTS = 32;

const router = useRouter();
const menuStore = useMenuStore();

interface QuickEntry {
  path: string;
  title: string;
  icon: ReturnType<typeof resolveMenuIcon>;
}

/** 收集一棵菜单子树中所有可跳转的叶子节点（有组件的真实页面） */
const collectLeaves = (menu: MenuRecord, out: MenuRecord[]) => {
  if (menu.children?.length) {
    for (const child of menu.children) {
      collectLeaves(child, out);
    }
  } else if (menu.component && menu.path) {
    out.push(menu);
  }
};

/** 按顶级菜单分组列出全部叶子（编辑弹窗用） */
const groups = computed<{ title: string; items: { id: string; title: string }[] }[]>(() => {
  const list = menuStore.getMenuList() ?? [];
  const result: { title: string; items: { id: string; title: string }[] }[] = [];
  for (const menu of list) {
    const leaves: MenuRecord[] = [];
    collectLeaves(menu, leaves);
    if (!leaves.length) continue;
    result.push({
      title: menu.meta?.title || menu.name || menu.path,
      items: leaves.map((leaf) => ({
        id: String(leaf.id ?? ''),
        title: leaf.meta?.title || leaf.name || leaf.path,
      })),
    });
  }
  return result;
});

/** 按 id 在菜单树中查找节点 */
const findMenuById = (menus: MenuRecord[], id: string): MenuRecord | null => {
  for (const menu of menus) {
    if (String(menu.id ?? '') === id) return menu;
    if (menu.children?.length) {
      const found = findMenuById(menu.children, id);
      if (found) return found;
    }
  }
  return null;
};

/** 用户的自定义菜单 id 列表；null = 未加载完成 */
const customIds = ref<string[] | null>(null);

const toEntry = (menu: MenuRecord): QuickEntry => ({
  path: menu.path,
  title: menu.meta?.title || menu.name || menu.path,
  icon: resolveMenuIcon(menu.meta?.icon),
});

const entries = computed<QuickEntry[]>(() => {
  const list = menuStore.getMenuList() ?? [];
  // 仅按用户自定义展示（保存顺序；菜单已失效的 id 自动跳过），无自定义时为空
  return (customIds.value ?? [])
    .map((id) => findMenuById(list, id))
    .filter((menu): menu is MenuRecord => !!menu && !!menu.path)
    .map(toEntry);
});

const loadShortcuts = async () => {
  const ids = await getUserShortcutsApi();
  customIds.value = ids;
};

// ---------- 编辑弹窗 ----------
const editOpen = ref(false);
const saving = ref(false);
const checkedIds = ref<string[]>([]);

const openEdit = () => {
  checkedIds.value = [...(customIds.value ?? [])];
  editOpen.value = true;
};

const handleSave = async () => {
  if (saving.value) return;
  saving.value = true;
  try {
    const ok = await saveUserShortcutsApi(checkedIds.value);
    if (ok) {
      message.success('快捷菜单已保存');
      editOpen.value = false;
      await loadShortcuts();
    } else {
      message.error('保存失败，请重试');
    }
  } finally {
    saving.value = false;
  }
};

/** 恢复默认：清空自定义记录，回退自动生成 */
const handleReset = async () => {
  if (saving.value) return;
  saving.value = true;
  try {
    const ok = await saveUserShortcutsApi([]);
    if (ok) {
      message.success('已恢复默认');
      checkedIds.value = [];
      editOpen.value = false;
      await loadShortcuts();
    } else {
      message.error('操作失败，请重试');
    }
  } finally {
    saving.value = false;
  }
};

const handleGo = (path: string) => {
  router.push(path);
};

onMounted(() => {
  loadShortcuts();
});
</script>

<style lang="scss" scoped>
.entry-grid {
  display: grid;
  grid-template-columns: repeat(16, 1fr);
  gap: 12px;
}

.entry-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 14px 4px;
  border-radius: 10px;
  cursor: pointer;
  transition: background-color 0.2s;

  &:hover {
    background-color: rgba(22, 119, 255, 0.06);

    .entry-icon {
      color: var(--xc-primary);
    }
  }
}

.entry-icon {
  font-size: 24px;
  color: var(--ant-color-text-secondary, rgba(0, 0, 0, 0.65));
  transition: color 0.2s;
}

.entry-title {
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  text-align: center;
}

.edit-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
  color: var(--xc-text-sub);
  font-size: 12px;

  .count-limit {
    color: #faad14;
  }
}

.edit-body {
  max-height: 420px;
  overflow-y: auto;
}

/* checkbox-group 根元素强制纵向排列，保证每个主菜单独占一行 */
.edit-group-wrap {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

/* 一个主菜单占一行：分组名固定在左，选项横向排布，放不下自动折行 */
.edit-group {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 0;
}

.edit-group-title {
  flex-shrink: 0;
  width: 96px;
  padding: 3px 0 3px 8px;
  border-left: 3px solid var(--xc-primary);
  color: var(--ant-color-text-secondary, rgba(0, 0, 0, 0.65));
  font-size: 13px;
  font-weight: 500;
  line-height: 22px;
}

.edit-checks {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 4px 16px;

  :deep(.ant-checkbox-wrapper) {
    display: flex;
    align-items: center;
    max-width: 100%;
    margin-left: 0;
    padding: 3px 8px;
    overflow: hidden;
    border-radius: 6px;
    transition: background-color 0.2s;

    .ant-checkbox + span {
      min-width: 0;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    &:hover {
      background-color: rgba(22, 119, 255, 0.06);
    }
  }
}
</style>
