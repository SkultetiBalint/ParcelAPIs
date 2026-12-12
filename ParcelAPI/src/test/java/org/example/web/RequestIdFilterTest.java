package org.example.web;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class RequestIdFilterTest {

    private final RequestIdFilter filter = new RequestIdFilter();

    private String run(MockHttpServletRequest request, MockHttpServletResponse response) throws Exception {
        AtomicReference<String> seenInChain = new AtomicReference<>();
        FilterChain chain = (req, res) -> seenInChain.set(RequestIdFilter.currentRequestId());
        filter.doFilter(request, response, chain);
        return seenInChain.get();
    }

    @Test
    void generatesIdWhenMissing_andExposesItInMdcAndResponse() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        String inChain = run(new MockHttpServletRequest(), response);

        assertThat(inChain).isNotBlank();
        assertThat(response.getHeader(RequestIdFilter.HEADER)).isEqualTo(inChain);
        assertThat(MDC.get(RequestIdFilter.MDC_KEY)).as("az MDC a kérés után kiürül").isNull();
    }

    @Test
    void keepsSafeIncomingId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(RequestIdFilter.HEADER, "gw-12345.abc");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThat(run(request, response)).isEqualTo("gw-12345.abc");
        assertThat(response.getHeader(RequestIdFilter.HEADER)).isEqualTo("gw-12345.abc");
    }

    @Test
    void replacesUnsafeIncomingId_toPreventLogInjection() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(RequestIdFilter.HEADER, "abc\nFAKE LOG LINE");

        String used = run(request, new MockHttpServletResponse());

        assertThat(used).isNotEqualTo("abc\nFAKE LOG LINE").doesNotContain("\n");
    }
}
