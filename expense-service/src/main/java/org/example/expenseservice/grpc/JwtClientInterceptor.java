package org.example.expenseservice.grpc;

import io.grpc.*;
import org.springframework.stereotype.Component;

@Component
public class JwtClientInterceptor implements ClientInterceptor {

    public static final Metadata.Key<String> AUTH_HEADER =
            Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER);

    private static final ThreadLocal<String> CURRENT_BEARER = new ThreadLocal<>();

    public static void setBearerToken(String bearerHeader) {
        CURRENT_BEARER.set(bearerHeader);
    }

    public static void clear() {
        CURRENT_BEARER.remove();
    }

    @Override
    public <ReqT, RespT> ClientCall<ReqT, RespT> interceptCall(
            MethodDescriptor<ReqT, RespT> method,
            CallOptions callOptions,
            Channel next
    ) {
        return new ForwardingClientCall.SimpleForwardingClientCall<>(next.newCall(method, callOptions)) {
            @Override
            public void start(Listener<RespT> responseListener, Metadata headers) {
                String bearer = CURRENT_BEARER.get();
                if (bearer != null && !bearer.isBlank()) {
                    headers.put(AUTH_HEADER, bearer);
                }
                super.start(responseListener, headers);
            }
        };
    }
}
