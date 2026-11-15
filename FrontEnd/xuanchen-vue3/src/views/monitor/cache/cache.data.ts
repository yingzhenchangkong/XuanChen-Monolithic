export const columns = [
  {
    title: '#',
    dataIndex: '',
    key: 'rowIndex',
    align: 'center',
    width: 60,
    customRender:
      ({ index }: { index: number }) => index + 1,
  },
  {
    title: '描述(description)',
    dataIndex: 'description',
    align: 'left',
    width: 150
  },
  {
    title: '键(key)',
    dataIndex: 'key',
    align: 'left',
    width: 150
  },
  {
    title: '值(value)',
    dataIndex: 'value',
    align: 'left',
  },
];

/** 键明细表格列（图表视图下方） */
export const keyColumns = [
  {
    title: '键名(keyName)',
    dataIndex: 'keyName',
    align: 'left',
    ellipsis: true,
  },
  {
    title: '类型(type)',
    dataIndex: 'type',
    align: 'center',
    width: 90,
  },
  {
    title: 'TTL(秒)',
    dataIndex: 'ttl',
    align: 'center',
    width: 100,
    customRender: ({ text }: { text: unknown }) =>
      Number(text) === -1 ? '永不过期' : text,
  },
  {
    title: '大小(size)',
    dataIndex: 'size',
    align: 'center',
    width: 110,
  },
];