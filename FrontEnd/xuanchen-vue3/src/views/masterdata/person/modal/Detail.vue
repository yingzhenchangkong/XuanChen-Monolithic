<template>
  <a-modal v-model:open="visible" title="人员档案" :width="900" :footer="null">
    <div class="resume">
      <!-- 头部：照片 + 姓名 + 部门/岗位 + 身份标签 + 快捷联系方式 -->
      <header class="resume-header">
        <div class="resume-avatar">
          <a-image v-if="photoUrl" :src="photoUrl" :width="80" :height="100" class="resume-avatar__img" />
          <div v-else class="resume-avatar__empty">
            <UserOutlined />
          </div>
        </div>
        <div class="resume-header__main">
          <div class="resume-name">{{ text(model.realName) }}</div>
          <div class="resume-headline">{{ headline }}</div>
          <div class="resume-tags">
            <a-tag :color="typeMeta.color">{{ typeMeta.text }}</a-tag>
            <a-tag :color="statusMeta.color">{{ statusMeta.text }}</a-tag>
            <a-tag v-if="text(model.personCode) !== '-'" class="resume-tags__code">工号 {{ model.personCode }}</a-tag>
          </div>
        </div>
        <div class="resume-contact">
          <div class="resume-contact__row">
            <PhoneOutlined />
            <span>{{ text(model.mobile) }}</span>
          </div>
          <div class="resume-contact__row">
            <MailOutlined />
            <span>{{ text(model.email) }}</span>
          </div>
        </div>
      </header>

      <div class="resume-body">
        <!-- 基本信息 -->
        <section class="resume-section">
          <h3 class="resume-section__title">基本信息</h3>
          <div class="info-grid info-grid--4">
            <div class="info-item">
              <span class="info-label">性别</span><span class="info-value">{{ mapText(genderMap, model.gender) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">出生日期</span><span class="info-value">{{ text(model.birthday) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">民族</span><span class="info-value">{{ text(model.nation) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">籍贯</span><span class="info-value">{{ text(model.nativePlace) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">婚姻状况</span><span class="info-value">{{ mapText(maritalMap, model.maritalStatus) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">最高学历</span><span class="info-value">{{ mapText(educationMap, model.education) }}</span>
            </div>
            <div class="info-item info-item--half">
              <span class="info-label">身份证号</span><span class="info-value">{{ text(model.idCard) }}</span>
            </div>
            <div class="info-item info-item--full">
              <span class="info-label">户籍 / 常住地址</span><span class="info-value">{{ text(model.address) }}</span>
            </div>
          </div>
        </section>

        <!-- 联系方式 -->
        <section class="resume-section">
          <h3 class="resume-section__title">联系方式</h3>
          <div class="info-grid info-grid--4">
            <div class="info-item">
              <span class="info-label">手机号</span><span class="info-value">{{ text(model.mobile) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">邮箱</span><span class="info-value">{{ text(model.email) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">紧急联系人</span><span class="info-value">{{ text(model.emergencyContact) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">紧急联系电话</span><span class="info-value">{{ text(model.emergencyPhone) }}</span>
            </div>
          </div>
        </section>

        <!-- 任职信息 -->
        <section class="resume-section">
          <h3 class="resume-section__title">任职信息</h3>
          <div class="info-grid info-grid--5">
            <div class="info-item">
              <span class="info-label">所属部门</span><span class="info-value">{{ text(model.deptNames) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">岗位</span><span class="info-value">{{ text(model.postNames) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">人员编码</span><span class="info-value">{{ text(model.personCode) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">入职日期</span><span class="info-value">{{ text(model.entryDate) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">离职日期</span><span class="info-value">{{ text(model.leaveDate) }}</span>
            </div>
          </div>
        </section>

        <!-- 档案信息 -->
        <section class="resume-section resume-section--meta">
          <h3 class="resume-section__title">档案信息</h3>
          <div class="info-grid info-grid--4">
            <div class="info-item">
              <span class="info-label">创建时间</span><span class="info-value">{{ text(model.createTime) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">最后更新时间</span><span class="info-value">{{ text(model.updateTime) }}</span>
            </div>
          </div>
        </section>
      </div>

      <div class="resume-footer">
        <a-button @click="handleClose">关闭</a-button>
      </div>
    </div>
  </a-modal>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue';
import { MailOutlined, PhoneOutlined, UserOutlined } from '@ant-design/icons-vue';

import {
  educationMap,
  genderMap,
  maritalMap,
  personStatusMap,
  personTypeMap,
} from '../person.data';
import type { PersonRecord } from '../person.types';
import { getImageView } from '@/utils/ImageUtil';

const visible = ref(false);
const model = reactive<PersonRecord>({});

/** 空值统一显示为 - */
const text = (value: unknown) => (value === undefined || value === null || value === '' ? '-' : String(value));
/** 数值型字典（1男2女 等）转文本 */
const mapText = (map: Record<number, string>, value: unknown) => {
  if (value === undefined || value === null || value === '') return '-';
  return map[Number(value)] ?? String(value);
};
/** 带颜色的字典（人员类型 / 人员状态）取 text + color，用于头部标签 */
const typedMeta = (map: Record<number, { text: string; color: string }>, value: unknown) => {
  if (value === undefined || value === null || value === '') return { text: '-', color: 'default' };
  return map[Number(value)] ?? { text: String(value), color: 'default' };
};

const typeMeta = computed(() => typedMeta(personTypeMap, model.personType));
const statusMeta = computed(() => typedMeta(personStatusMap, model.status));
/** 头部副标题：部门 · 岗位；都没有时退回人员编码 */
const headline = computed(() => {
  const parts = [model.deptNames, model.postNames]
    .map((value) => (value ? String(value) : ''))
    .filter(Boolean);
  return parts.length ? parts.join(' · ') : (model.personCode ? `人员编码 ${model.personCode}` : '-');
});
/** 档案照片转可访问地址；getImageView 返回 null 时展示默认头像 */
const photoUrl = computed(() => (model.photo ? getImageView(String(model.photo)) ?? '' : ''));

/** 打开详情弹窗（部门/岗位名称由列表接口一并回传） */
const show = (records: PersonRecord) => {
  const target = model as Record<string, unknown>;
  Object.keys(target).forEach((key) => {
    delete target[key];
  });
  Object.assign(model, records);
  visible.value = true;
};

const handleClose = () => {
  visible.value = false;
};

defineExpose({ show });
</script>

<style scoped>
.resume {
  background: var(--xc-bg-container);
}

/* ===== 头部：类似简历首页的姓名区 ===== */
/* 🔴 颜色一律走 --xc-* 变量：此前硬编码浅色渐变/深色文字，暗色主题下白卡片残留、深字压深底不可读 */
.resume-header {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 14px 18px;
  background: var(--xc-primary-bg);
  border: 1px solid var(--xc-border);
  border-radius: 6px;
}

.resume-avatar {
  flex: 0 0 auto;
}

.resume-avatar__img {
  border: 2px solid var(--xc-bg-container);
  border-radius: 4px;
  box-shadow: 0 1px 6px rgb(0 0 0 / 12%);
}

/* a-image 内部的 img 才是实际图片，按证件照比例裁剪而不是拉伸 */
.resume-avatar__img :deep(img) {
  object-fit: cover;
}

.resume-avatar__empty {
  width: 80px;
  height: 100px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 34px;
  color: var(--xc-text-muted);
  background: var(--xc-bg-container);
  border: 1px solid var(--xc-border);
  border-radius: 4px;
}

.resume-header__main {
  flex: 1 1 auto;
  min-width: 0;
}

.resume-name {
  font-size: 20px;
  font-weight: 600;
  line-height: 1.25;
  color: var(--xc-text-main);
}

.resume-headline {
  margin-top: 2px;
  font-size: 13px;
  color: var(--xc-text-sub);
}

.resume-tags {
  margin-top: 8px;
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.resume-tags .ant-tag {
  margin: 0;
}

/* 工号标签：显式走变量，不用 color="default"（暗色算法下渲染成白底白字） */
.resume-tags__code {
  color: var(--xc-text-sub);
  background: transparent;
  border-color: var(--xc-border);
}

.resume-contact {
  flex: 0 0 auto;
  min-width: 180px;
  padding-left: 16px;
  border-left: 1px solid var(--xc-border);
  color: var(--xc-text-sub);
  font-size: 12px;
}

.resume-contact__row {
  display: flex;
  align-items: center;
  gap: 6px;
  line-height: 20px;
  word-break: break-all;
}

.resume-contact__row .anticon {
  color: var(--xc-primary);
}

/* ===== 正文分区 ===== */
.resume-body {
  max-height: 54vh;
  margin-top: 12px;
  padding-right: 6px;
  overflow-y: auto;
}

.resume-section {
  margin-bottom: 12px;
}

.resume-section:last-child {
  margin-bottom: 0;
}

.resume-section__title {
  margin: 0 0 8px;
  padding-left: 8px;
  font-size: 14px;
  font-weight: 600;
  line-height: 16px;
  color: var(--xc-text-main);
  border-left: 3px solid var(--xc-primary);
}

.resume-section--meta .resume-section__title {
  border-left-color: var(--xc-border);
  color: var(--xc-text-muted);
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  column-gap: 16px;
  row-gap: 8px;
}

.info-grid--4 {
  grid-template-columns: repeat(4, minmax(0, 1fr));
}

.info-grid--5 {
  grid-template-columns: repeat(5, minmax(0, 1fr));
  column-gap: 12px;
}

.info-item {
  min-width: 0;
}

.info-item--half {
  grid-column: span 2;
}

.info-item--full {
  grid-column: 1 / -1;
}

.info-label {
  display: block;
  margin-bottom: 2px;
  font-size: 12px;
  line-height: 16px;
  color: var(--xc-text-sub);
}

.info-value {
  display: block;
  font-size: 13px;
  line-height: 20px;
  color: var(--xc-text-main);
  word-break: break-all;
}

.resume-section--meta .info-value {
  color: var(--xc-text-muted);
}

.resume-footer {
  margin-top: 4px;
  padding-top: 8px;
  border-top: 1px solid var(--xc-border);
  text-align: right;
}
</style>
