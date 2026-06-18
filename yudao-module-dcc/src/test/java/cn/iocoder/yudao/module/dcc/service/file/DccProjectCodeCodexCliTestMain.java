package cn.iocoder.yudao.module.dcc.service.file;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class DccProjectCodeCodexCliTestMain {

    private DccProjectCodeCodexCliTestMain() {
    }

    public static void main(String[] args) throws Exception {
        List<String> arguments = List.of(args);
        int execIndex = arguments.indexOf("exec");
        int approvalIndex = arguments.indexOf("--ask-for-approval");
        if (execIndex < 0) {
            System.err.println("error: missing exec subcommand");
            System.exit(2);
        }
        if (approvalIndex < 0 || approvalIndex > execIndex) {
            System.err.println("error: unexpected argument '--ask-for-approval' found");
            System.exit(2);
        }
        int outputIndex = arguments.indexOf("--output-last-message");
        if (outputIndex < 0 || outputIndex + 1 >= arguments.size()) {
            System.err.println("error: missing --output-last-message");
            System.exit(2);
        }
        String payload = arguments.contains("non-json")
                ? "not-json"
                : "{\"projectCodeId\":700,\"matchType\":\"PROJECT_CODE\",\"matchText\":\"CODE-A\"}";
        Files.writeString(Path.of(arguments.get(outputIndex + 1)), payload, StandardCharsets.UTF_8);
    }
}
