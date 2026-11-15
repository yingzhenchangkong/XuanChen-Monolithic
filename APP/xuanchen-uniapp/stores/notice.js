import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getAction, postAction } from '@/utils/http'
import { addMessageListener, removeMessageListener } from '@/utils/ws'

export const useNoticeStore = defineStore('notice', () => {
	const noticeList = ref([])
	const unreadCount = ref(0)
	const loading = ref(false)
	const loaded = ref(false)

	function onWsMessage(msg) {
		if (msg && msg.type === 'notice') {
			fetchUnreadCount()
		}
	}

	function startListening() {
		addMessageListener(onWsMessage)
	}

	function stopListening() {
		removeMessageListener(onWsMessage)
	}

	async function fetchUnreadCount() {
		try {
			// 后端返回 Map{userName,count}，不是裸数字
			const res = await getAction('/system/notice/getNoticeCount', null, { showError: false })
			if (res.code === 200) {
				unreadCount.value = Number(res.data?.count ?? 0) || 0
			}
		} catch {}
	}

	async function fetchNoticeList(params = {}) {
		loading.value = true
		try {
			// 后端 listUser 只认 pageNo/pageSize，旧的 current/size 会永远拿第一页
			const { current = 1, size = 10, ...rest } = params
			const res = await getAction('/system/notice/listUser', {
				...rest,
				pageNo: current,
				pageSize: size
			})
			if (res.code === 200 && res.data) {
				const pageData = res.data
				if (current === 1) {
					noticeList.value = pageData.records || []
				} else {
					noticeList.value = [...noticeList.value, ...(pageData.records || [])]
				}
				loaded.value = true
				return pageData
			}
		} catch {} finally {
			loading.value = false
		}
	}

	/** 通知详情：列表只回 contentText 摘要，正文由服务端派生的 html / nodes 返回 */
	async function fetchNoticeDetail(id) {
		return await getAction('/system/notice/detail', { id })
	}

	/** 入参是 sys_notice_status 的主键 noticeStatusId，不是通知 id */
	async function markAsRead(noticeStatusId) {
		if (!noticeStatusId) return
		try {
			const res = await postAction('/system/notice/setRead', { noticeStatusId })
			if (res.code === 200) {
				const item = noticeList.value.find(n => n.noticeStatusId === noticeStatusId)
				if (item) item.readStatus = 1
				if (unreadCount.value > 0) unreadCount.value--
			}
		} catch {}
	}

	async function markAllAsRead() {
		try {
			const res = await postAction('/system/notice/setReadAll', {})
			if (res.code === 200) {
				noticeList.value.forEach(n => n.readStatus = 1)
				unreadCount.value = 0
			}
		} catch {}
	}

	function reset() {
		noticeList.value = []
		unreadCount.value = 0
		loaded.value = false
	}

	return {
		noticeList, unreadCount, loading, loaded,
		fetchUnreadCount, fetchNoticeList, fetchNoticeDetail, markAsRead, markAllAsRead,
		startListening, stopListening, reset
	}
})
