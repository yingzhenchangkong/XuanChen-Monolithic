<template>
	<view class="detail-page">
		<view class="detail-header" v-if="notice">
			<text class="detail-title">{{ notice.title }}</text>
			<view class="detail-meta">
				<view class="meta-tag">
					<text class="tag-text">{{ notice.noticeType === '1' ? '通知' : '公告' }}</text>
				</view>
				<text class="meta-time">{{ notice.createTime }}</text>
			</view>
		</view>

		<view class="detail-content" v-if="notice">
			<rich-text :nodes="richNodes" />
		</view>

		<view class="detail-actions" v-if="notice && readStatus !== 1">
			<button class="action-btn" @click="handleMarkRead">标记为已读</button>
		</view>

		<view class="loading-area" v-if="loading">
			<text class="loading-text">加载中...</text>
		</view>

		<empty-state v-if="!loading && !notice" text="通知不存在或已删除" icon="📭" />
	</view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getAction } from '@/utils/http'
import { useNoticeStore } from '@/stores/notice'
import EmptyState from '@/components/empty-state.vue'

const noticeStore = useNoticeStore()
const notice = ref(null)
const loading = ref(true)
const readStatus = ref(0)
const noticeStatusId = ref('')

/** 服务端派生的 nodes 与 APP rich-text 一一对应；旧数据回退到净化 HTML / 纯文本 */
const richNodes = computed(() => {
	const n = notice.value
	if (!n) return '暂无内容'
	if (Array.isArray(n.nodes) && n.nodes.length) return n.nodes
	return n.html || n.text || '暂无内容'
})

onMounted(async () => {
	const pages = getCurrentPages()
	const page = pages[pages.length - 1]
	const id = page.options?.id
	noticeStatusId.value = page.options?.nsid || ''
	if (!id) {
		loading.value = false
		return
	}
	const cached = noticeStore.noticeList.find(n => n.id === id || n.id == id)
	if (cached) {
		readStatus.value = cached.readStatus ?? 0
		noticeStatusId.value = noticeStatusId.value || cached.noticeStatusId || ''
	}
	const fallback = () => {
		if (cached) {
			notice.value = {
				title: cached.title,
				createTime: cached.createTime,
				noticeType: cached.noticeType,
				html: '',
				text: cached.contentText,
				nodes: []
			}
		}
	}
	try {
		// 列表接口不再回 HTML 全文，正文改走带归属校验的详情接口
		const res = await getAction('/system/notice/detail', { id })
		if (res.code === 200 && res.data) {
			notice.value = { ...res.data, noticeType: cached?.noticeType }
		} else {
			fallback()
		}
	} catch {
		fallback()
	} finally {
		loading.value = false
	}
})

async function handleMarkRead() {
	if (!noticeStatusId.value) return
	await noticeStore.markAsRead(noticeStatusId.value)
	readStatus.value = 1
	uni.showToast({ title: '已标记为已读', icon: 'success' })
}
</script>

<style scoped>
.detail-page {
	min-height: 100vh;
	background: #fff;
	padding: 0 32rpx;
}
.detail-header {
	padding: 32rpx 0 20rpx;
	border-bottom: 1rpx solid #f0f0f0;
}
.detail-title {
	font-size: 36rpx;
	color: #333;
	font-weight: bold;
	line-height: 1.5;
}
.detail-meta {
	display: flex;
	align-items: center;
	margin-top: 16rpx;
}
.meta-tag {
	background: #e6f7ff;
	padding: 4rpx 16rpx;
	border-radius: 6rpx;
	margin-right: 16rpx;
}
.tag-text { font-size: 22rpx; color: #1890ff; }
.meta-time { font-size: 24rpx; color: #999; }

.detail-content {
	padding: 32rpx 0;
	font-size: 28rpx;
	color: #333;
	line-height: 1.8;
}

.detail-actions {
	padding: 20rpx 0 40rpx;
}
.action-btn {
	width: 100%;
	height: 80rpx;
	background: #1890ff;
	color: #fff;
	font-size: 28rpx;
	border-radius: 40rpx;
	border: none;
	display: flex;
	align-items: center;
	justify-content: center;
}

.loading-area {
	padding: 100rpx 0;
	text-align: center;
}
.loading-text { font-size: 28rpx; color: #999; }
</style>
