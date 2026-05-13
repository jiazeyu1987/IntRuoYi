package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import java.io.IOException;

@FunctionalInterface
public interface MesProBatchRecordLegacyDocConverter {

    byte[] convertToDocx(String originalFileName, byte[] content) throws IOException;
}
