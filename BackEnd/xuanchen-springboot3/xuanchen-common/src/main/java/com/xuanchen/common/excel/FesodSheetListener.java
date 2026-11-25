package com.xuanchen.common.excel;


import org.apache.fesod.sheet.context.AnalysisContext;
import org.apache.fesod.sheet.event.AnalysisEventListener;

import java.util.ArrayList;
import java.util.List;

/**
 * Listener-->FesodSheet
 *
 * @author XuanChen
 * @date 2023-03-27
 */
public class FesodSheetListener<T> extends AnalysisEventListener<T> {
    /**
     * 单次导入行数硬上限：监听器必须全量缓存行对象供判重/统计，无上限时超大 Excel 会把堆撑爆。
     * 默认 5000 高于各业务页现有上限（如人员导入 1000），正常导入不受影响。
     */
    private static final int DEFAULT_MAX_ROWS = 5000;
    private final int maxRows;
    private int rowCount;

    //用于存储读取到的Excel数据对象列表
    private List<T> dataList = new ArrayList<T>();

    public FesodSheetListener() {
        this(DEFAULT_MAX_ROWS);
    }

    public FesodSheetListener(int maxRows) {
        this.maxRows = maxRows > 0 ? maxRows : DEFAULT_MAX_ROWS;
    }

    @Override
    public void invoke(T t, AnalysisContext analysisContext) {
        // 超限快速失败，避免无上限缓冲把堆撑爆；BusinessException 由全局处理器返回明确提示
        if (++rowCount > maxRows) {
            throw new com.xuanchen.common.exception.BusinessException(400,
                    "单次导入不能超过 " + maxRows + " 条数据，请拆分文件后重试");
        }
        //每读取一行数据，就将其添加到dataList中
        dataList.add(t);
    }

    @Override
    public void doAfterAllAnalysed(AnalysisContext analysisContext) {
        // 当所有数据读取完成后，可以在这里进行一些后续操作，如打印读取到的数据数量
        //System.out.println("读取完成，共读取了 " + dataList.size() + " 条数据");
    }

    //提供一个方法用于获取存储数据的列表
    public List<T> getDataList() {
        return dataList;
    }
}
