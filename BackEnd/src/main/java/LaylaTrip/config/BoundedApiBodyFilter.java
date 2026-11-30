package LaylaTrip.config;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Set;

final class BoundedApiBodyFilter extends OncePerRequestFilter {
    static final int MAX_BYTES = 262144;
    private static final Set<String> BODY_METHODS=Set.of("POST","PUT","PATCH","DELETE");

    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)
            throws IOException,ServletException {
        String path=request.getRequestURI().substring(request.getContextPath().length());
        if (!path.startsWith("/api/") || !BODY_METHODS.contains(request.getMethod())) {
            chain.doFilter(request,response);
            return;
        }
        String encoding=request.getHeader("Content-Encoding");
        if (encoding!=null && !encoding.equalsIgnoreCase("identity")) {
            response.setStatus(415);
            return;
        }
        if (request.getContentLengthLong()>MAX_BYTES) { response.setStatus(413); return; }
        byte[] body=request.getInputStream().readNBytes(MAX_BYTES+1);
        if (body.length>MAX_BYTES) { response.setStatus(413); return; }
        chain.doFilter(new HttpServletRequestWrapper(request) {
            private final ByteArrayInputStream bytes=new ByteArrayInputStream(body);
            private final ServletInputStream stream=new ServletInputStream() {
                @Override public int read() { return bytes.read(); }
                @Override public int read(byte[] value,int offset,int length) { return bytes.read(value,offset,length); }
                @Override public boolean isFinished() { return bytes.available()==0; }
                @Override public boolean isReady() { return true; }
                @Override public void setReadListener(ReadListener listener) { throw new UnsupportedOperationException(); }
            };
            @Override public ServletInputStream getInputStream() { return stream; }
            @Override public BufferedReader getReader() { return new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8)); }
        },response);
    }
}
