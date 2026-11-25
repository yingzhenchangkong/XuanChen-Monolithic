import { onUnmounted, reactive, ref } from 'vue';
import { getAction, putAction, deleteAction, uploadAction, exportAction, postAction } from '@/utils/httpAction';
import { message } from 'ant-design-vue';
import type { Result, PageResult, PageQuery } from '@/types/api';

/** 异步导出任务进度（后端 /task/export/progress 返回） */
interface ExportTaskProgress {
  taskId: string;
  name: string;
  status: 'RUNNING' | 'SUCCESS' | 'FAILED';
  processed: number;
  fileName?: string;
  downloadUrl?: string;
  error?: string;
}

/** 列表页各操作接口地址集合（均可选，按页面能力传） */
export interface UseListUrlConfig {
  list?: string;
  delete?: string;
  deleteBatch?: string;
  revert?: string;
  revertBatch?: string;
  exportExcel?: string;
  /** 异步导出端点：配置后导出走「提交任务→轮询进度→下载」流程，不再走 exportExcel 同步下载 */
  exportExcelAsync?: string;
  importExcel?: string;
  [key: string]: string | undefined;
}

export interface UseListOptions<T = Record<string, unknown>, Q extends PageQuery = PageQuery> {
  url?: UseListUrlConfig;
  queryParams?: Q;
}

/** 表格行键 */
type RowKey = string | number;

/**
 * 通用列表逻辑：
 * @param T  列表行数据类型（dataSource / selectedRows）
 * @param Q  查询参数类型，需包含分页字段，默认 PageQuery
 */
export const useList = <T = Record<string, unknown>, Q extends PageQuery = PageQuery>(
  opts: UseListOptions<T, Q> = {},
) => {
  const {
    url = {},
    queryParams = {} as Q,
  } = opts

  /** 数据源 */
  const dataSource = ref<T[]>([]);
  /** 分页参数 */
  const ipagination = reactive({
    current: 1,//当前页数
    pageSize: 10,//每页显示XX条数据
    pageSizeOptions: ['10', '20', '50'],//设置pageSize的可选值，页面可以通过下拉框进行选择
    showTotal: (total: number) => `共 ${total} 条`,//展示共有XX条数据
    showQuickJumper: true,//显示跳转到多少页
    showSizeChanger: true,//显示修改pageSize的下拉框
    total: 0,//数据总数
  })
  /** 表格加载状态 */
  const loading = ref(true);
  /** 传入弹窗标题 */
  const operationTitle = ref('');
  /** 打开子组件ID */
  const refOperation = ref<{ add: () => void; edit: (record: T) => void }>();
  /** 已选择行的键与行数据（reactive 对泛型 T 会做深层 Unwrap，此处断言保持 T[] 原样） */
  const state = reactive({
    selectedRowKeys: [] as RowKey[],
    selectedRows: [] as T[],
  }) as { selectedRowKeys: RowKey[], selectedRows: T[] };
  /** 选择行改变时 改变已选择行的数组 */
  const onSelectChange = (selectedRowKeys: RowKey[], selectedRows: T[]) => {
    state.selectedRowKeys = selectedRowKeys;
    state.selectedRows = selectedRows;
  };
  /** 取消选择 */
  const handleCancelSelect = () => {
    state.selectedRowKeys = [];
    state.selectedRows = [];
  }
  /** 列表请求序号：快速翻页/切条件时只接受最后一次请求的结果，防止旧响应覆盖新页数据 */
  let loadSeq = 0;
  /** 加载列表 */
  const loadData = async () => {
    if (!url.list) {
      message.error('请设置url.list属性!');
      return;
    }
    const seq = ++loadSeq;
    try {
      loading.value = true;
      // timeRange 是 rangePicker 的纯 UI 字段（后端只用 beginTime/endTime），
      // 直接发送会被序列化为 timeRange[0]=... 污染查询。统一在这里剔除，
      // 页面不再需要「临时清空 + 微任务还原」的脆弱写法（依赖 XCListPage 内部同步时序）。
      const requestParams = { ...queryParams } as Record<string, unknown>;
      delete requestParams.timeRange;
      const res: Result<PageResult<T>> = await getAction<PageResult<T>>(url.list, requestParams);
      // 过期响应直接丢弃：不写表格、不弹错、也不关闭 loading（由最新请求负责收尾）
      if (seq !== loadSeq) return;
      // 必须判 code：HTTP 200 但业务失败（如 SQL 异常被统一包装）时 data 可能为 null，
      // 不判 code 直接取 res.data.records 会抛错或静默显示旧/空数据，掩盖真实失败原因。
      // 错误提示由响应拦截器/业务约定统一处理，这里只需保证不用错误响应覆盖表格。
      if (res && res.code === 200 && res.data) {
        dataSource.value = res.data.records;
        ipagination.total = res.data.total || 0;
        handleCancelSelect();
      } else if (res) {
        message.error(res.msg || '列表加载失败！');
      }
    } catch {
      // HTTP 4xx/5xx、超时、断网等已由响应拦截器统一提示，这里不再重复弹错
    } finally {
      if (seq === loadSeq) loading.value = false;
    }
  }
  /** 添加 */
  const handleAdd = () => {
    operationTitle.value = '新增';
    refOperation.value?.add();
  }
  /** 编辑 */
  const handleEdit = (record: T) => {
    operationTitle.value = '编辑';
    refOperation.value?.edit(record);
  }
  /** 统一处理无数据的增删改响应：成功提示并刷新，失败仅提示后端 msg */
  const isSuccess = (res: Result) => res.code === 200;
  /** 删除 */
  const handleDelete = async (id: RowKey) => {
    if (!url.delete) {
      message.error('请设置url.delete属性!');
      return;
    }
    try {
      const res = await deleteAction(url.delete, { id });
      if (isSuccess(res)) {
        message.success(res.msg);
        await loadData();
      } else {
        message.warning(res.msg);
      }
    } catch {
      message.error('删除失败!');
    }
  }
  /** 批量删除 */
  const handleDeleteBatch = async () => {
    if (!url.deleteBatch) {
      message.error('请设置url.deleteBatch属性!');
      return;
    }
    if (state.selectedRowKeys.length <= 0) {
      message.warning('请选择一条记录！');
      return;
    } else {
      const ids = state.selectedRowKeys.join(',');
      try {
        const res = await deleteAction(url.deleteBatch, { ids });
        if (isSuccess(res)) {
          message.success(res.msg);
          await loadData();
        } else {
          message.warning(res.msg);
        }
      } catch {
        message.error('删除失败!');
      }
    }
  }
  /** 回收站 还原 */
  const handleRevert = async (id: RowKey) => {
    if (!url.revert) {
      message.error('请设置url.revert属性!');
      return;
    }
    try {
      const res = await putAction(url.revert, { id });
      if (isSuccess(res)) {
        message.success(res.msg);
        await loadData();
      } else {
        message.warning(res.msg);
      }
    } catch {
      message.error('还原失败!');
    }
  }
  /** 回收站 批量还原*/
  const handleRevertBatch = async () => {
    if (!url.revertBatch) {
      message.error('请设置url.revertBatch属性!');
      return;
    }
    if (state.selectedRowKeys.length <= 0) {
      message.warning('请选择一条记录！');
      return;
    } else {
      const ids = state.selectedRowKeys.join(',');
      try {
        const res = await putAction(url.revertBatch, { ids });
        if (isSuccess(res)) {
          message.success(res.msg);
          await loadData();
        } else {
          message.warning(res.msg);
        }
      } catch {
        message.error('还原失败!');
      }
    }
  }
  /**
   * 解析 Blob 是否为后端 JSON 错误体（未登录/无权限/业务失败时，HTTP 可能仍为 200，
   * 但响应拦截器对 responseType=blob 一律返回 Blob，不解析就会把错误 JSON 当成 Excel 落盘成损坏文件）
   */
  const tryParseJsonBlob = async (blob: Blob): Promise<Result | null> => {
    if (!/json/i.test(blob.type || '')) {
      return null;
    }
    try {
      return JSON.parse(await blob.text()) as Result;
    } catch {
      return null;
    }
  }
  /** 异步导出轮询的消息 key、间隔与超时 */
  const EXPORT_MSG_KEY = 'xc-export-task';
  const EXPORT_POLL_INTERVAL = 1000;
  const EXPORT_MAX_WAIT = 10 * 60 * 1000;
  /** 导出任务序号：重新导出或组件卸载时递增，旧轮询据此立即退出 */
  let exportSeq = 0;
  let exportTimer: ReturnType<typeof setTimeout> | null = null;

  /** 取消进行中的导出轮询：组件卸载时调用，避免继续操作已卸载的 UI */
  const cancelExport = () => {
    exportSeq++;
    if (exportTimer) {
      clearTimeout(exportTimer);
      exportTimer = null;
    }
    message.destroy(EXPORT_MSG_KEY);
  };
  onUnmounted(cancelExport);

  /** 等待下一次轮询；返回 false 表示期间已被取消 */
  const waitForNextPoll = (seq: number): Promise<boolean> =>
    new Promise((resolve) => {
      exportTimer = setTimeout(() => {
        exportTimer = null;
        resolve(seq === exportSeq);
      }, EXPORT_POLL_INTERVAL);
    });

  /** 异步导出：提交任务 → 每 1 秒轮询进度 → 成功后凭预签名地址触发下载 */
  const handleAsyncExport = async (title: string) => {
    const seq = ++exportSeq;
    try {
      const res = await postAction<string>(url.exportExcelAsync!, {});
      if (seq !== exportSeq) return;
      if (res.code !== 200 || !res.data) {
        message.error(res.msg || '提交导出任务失败!');
        return;
      }
      const taskId = res.data;
      message.loading({ content: '正在生成导出文件…', key: EXPORT_MSG_KEY, duration: 0 });
      const startedAt = Date.now();
      while (Date.now() - startedAt < EXPORT_MAX_WAIT) {
        // 可取消等待：卸载/重新导出时不残留定时器，也不再发轮询请求
        if (!(await waitForNextPoll(seq))) return;
        let progressRes: Result<ExportTaskProgress>;
        try {
          // 单次轮询失败（网络抖动）不中断，继续下一轮
          progressRes = await getAction<ExportTaskProgress>('/task/export/progress', { taskId });
        } catch {
          continue;
        }
        // 请求返回期间可能已取消，不再写消息、不触发下载
        if (seq !== exportSeq) return;
        if (progressRes.code !== 200 || !progressRes.data) {
          // 任务不存在或已过期（如服务重启导致进度丢失）
          message.error({ content: progressRes.msg || '导出任务不存在或已过期!', key: EXPORT_MSG_KEY, duration: 5 });
          return;
        }
        const progress = progressRes.data;
        if (progress.status === 'SUCCESS' && progress.downloadUrl) {
          message.success({ content: '导出完成，已开始下载', key: EXPORT_MSG_KEY, duration: 3 });
          triggerDownload(progress.downloadUrl, progress.fileName || `${title}.xlsx`);
          return;
        }
        if (progress.status === 'FAILED') {
          message.error({ content: progress.error || '导出失败!', key: EXPORT_MSG_KEY, duration: 5 });
          return;
        }
        message.loading({
          content: `正在生成导出文件…${progress.processed > 0 ? `已处理 ${progress.processed} 条` : ''}`,
          key: EXPORT_MSG_KEY,
          duration: 0,
        });
      }
      message.error({ content: '导出超时，请稍后重试!', key: EXPORT_MSG_KEY, duration: 5 });
    } catch (error) {
      if (seq !== exportSeq) return;
      message.destroy(EXPORT_MSG_KEY);
      // HTTP 4xx/5xx、超时、断网等已由 httpRequest 响应拦截器统一提示
      console.warn('【useList】异步导出失败:', error);
    }
  }
  /** 凭 URL 触发浏览器下载（响应带 Content-Disposition: attachment，不会发生页面跳转） */
  const triggerDownload = (fileUrl: string, fileName: string) => {
    const link = document.createElement('a');
    link.style.display = 'none';
    link.href = fileUrl;
    link.setAttribute('download', fileName);
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  }
  /** 导出：配置了 exportExcelAsync 的页面走异步任务流程，否则保持同步下载 */
  const handleExport = async (title: string) => {
    if (url.exportExcelAsync) {
      await handleAsyncExport(title);
      return;
    }
    if (!url.exportExcel) {
      message.error('请设置url.exportExcel属性!');
      return;
    }
    try {
      const res = await exportAction(url.exportExcel, {});
      const data: Blob = res instanceof Blob ? res : new Blob([res]);
      // 保存前拦截：响应是 JSON 错误体时只提示错误，不生成损坏文件
      const errBody = await tryParseJsonBlob(data);
      if (errBody) {
        message.error(errBody.msg || '导出失败!');
        return;
      }
      const link = document.createElement('a');
      // 后端输出的是 .xlsx（OOXML），MIME 必须与之一致，不能再用 xls 的 vnd.ms-excel
      const blob = new Blob([data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' });
      link.style.display = 'none';
      link.href = URL.createObjectURL(blob);
      link.setAttribute('download', title + '.xlsx');
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);//下载完成移除元素
      URL.revokeObjectURL(link.href); // 释放URL 对象
    } catch (error) {
      // HTTP 4xx/5xx、超时、断网等已由 httpRequest 响应拦截器统一提示，这里不再重复弹“导出失败”
      console.warn('【useList】导出失败:', error);
    }
  }
  /** 导入（info 为 a-upload change 事件参数中携带原生 File 的片段） */
  const handleImport = async (info: { file: File }) => {
    if (!url.importExcel) {
      message.error('请设置url.importExcel属性!');
      return;
    }
    const formData = new FormData();
    formData.append('file', info.file);
    try {
      const res = await uploadAction(url.importExcel, formData);
      if (isSuccess(res)) {
        message.success(res.msg);
        await loadData();
      } else {
        message.error(res.msg);
      }
    }
    catch {
      message.error('导入失败!');
    }
  }
  /** 分页改变时触发的函数 */
  const handleTableChange = (pagination: { current: number; pageSize: number }) => {
    ipagination.current = pagination.current
    ipagination.pageSize = pagination.pageSize
    queryParams.pageNo = pagination.current
    queryParams.pageSize = pagination.pageSize
    loadData()
  }
  return {
    url, queryParams, loadData,
    operationTitle, refOperation,
    handleAdd, handleEdit, handleDelete, handleDeleteBatch, handleImport, handleExport, handleRevert, handleRevertBatch,
    dataSource, loading, ipagination, handleTableChange, state, onSelectChange, handleCancelSelect
  }
}
