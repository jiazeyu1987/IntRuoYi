package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.hutool.core.util.StrUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

class MesProBatchRecordWordComLegacyDocConverter implements MesProBatchRecordLegacyDocConverter {

    private static final long CONVERT_TIMEOUT_SECONDS = 120L;
    private static final int DOCX_FILE_FORMAT = 16;
    private static final String PYTHON_SCRIPT = String.join("\n",
            "import sys",
            "import win32com.client",
            "source = sys.argv[1]",
            "target = sys.argv[2]",
            "word = None",
            "doc = None",
            "try:",
            "    word = win32com.client.DispatchEx('Word.Application')",
            "    word.Visible = False",
            "    word.DisplayAlerts = 0",
            "    doc = word.Documents.Open(source, ReadOnly=True)",
            "    doc.SaveAs2(target, FileFormat=" + DOCX_FILE_FORMAT + ")",
            "finally:",
            "    if doc is not None:",
            "        doc.Close(False)",
            "    if word is not None:",
            "        word.Quit()"
    );

    @Override
    public byte[] convertToDocx(String originalFileName, byte[] content) throws IOException {
        String fileName = StrUtil.blankToDefault(originalFileName, "batch-record.doc");
        String lowerName = fileName.toLowerCase(Locale.ROOT);
        if (!lowerName.endsWith(".doc")) {
            throw new IOException("Legacy Word conversion only supports .doc inputs");
        }

        Path tempDir = Files.createTempDirectory("mes-batch-record-doc-");
        Path sourcePath = tempDir.resolve(fileName);
        String docxName = fileName.substring(0, fileName.length() - 4) + ".converted.docx";
        Path targetPath = tempDir.resolve(docxName);
        try {
            Files.write(sourcePath, content);
            runWordConversion(sourcePath, targetPath);
            if (!Files.exists(targetPath) || Files.size(targetPath) == 0) {
                throw new IOException("Legacy Word conversion produced no docx output");
            }
            return Files.readAllBytes(targetPath);
        } finally {
            try {
                Files.deleteIfExists(sourcePath);
                Files.deleteIfExists(targetPath);
                Files.deleteIfExists(tempDir);
            } catch (IOException ignored) {
                // Ignore temp cleanup failure; do not hide the main conversion result.
            }
        }
    }

    private void runWordConversion(Path sourcePath, Path targetPath) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(
                "python",
                "-c",
                PYTHON_SCRIPT,
                sourcePath.toString(),
                targetPath.toString()
        );
        Process process = builder.start();
        boolean finished;
        try {
            finished = process.waitFor(CONVERT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("Legacy Word conversion was interrupted", ex);
        }
        if (!finished) {
            process.destroyForcibly();
            throw new IOException("Legacy Word conversion timed out");
        }
        String stderr = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        if (process.exitValue() != 0) {
            throw new IOException("Legacy Word conversion failed: " + stderr);
        }
    }
}
