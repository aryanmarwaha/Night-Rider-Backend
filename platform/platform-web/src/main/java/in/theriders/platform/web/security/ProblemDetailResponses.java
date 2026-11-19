package in.theriders.platform.web.security;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

final class ProblemDetailResponses {

    private ProblemDetailResponses() {
    }

    /** All values are constants, so the JSON is built without user input. */
    static void write(HttpServletResponse response, int status, String title, String code, String detail)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"" + title + "\",\"status\":" + status
                + ",\"detail\":\"" + detail + "\",\"code\":\"" + code + "\"}");
    }
}
