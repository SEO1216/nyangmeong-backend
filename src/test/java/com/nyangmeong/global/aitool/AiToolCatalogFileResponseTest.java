package com.nyangmeong.global.aitool;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.nyangmeong.global.code.CommonCodeService;
import com.nyangmeong.global.code.CommonCodeSummary;
import com.nyangmeong.global.error.GlobalExceptionHandler;
import com.nyangmeong.global.file.FileController;
import com.nyangmeong.global.file.FileStore;
import com.nyangmeong.global.log.SensitiveDataMasker;
import com.nyangmeong.global.response.ApiResponse;
import com.nyangmeong.global.security.AuthMemberMapper;
import com.nyangmeong.global.security.SecurityConfig;
import com.nyangmeong.global.security.crypto.TokenHashUtil;
import com.nyangmeong.global.security.handler.ErrorResponseWriter;
import com.nyangmeong.global.security.handler.RestAccessDeniedHandler;
import com.nyangmeong.global.security.handler.RestAuthenticationEntryPoint;
import com.nyangmeong.global.security.jwt.JwtProperties;
import com.nyangmeong.global.security.jwt.JwtTokenProvider;
import com.nyangmeong.global.security.jwt.TokenCookies;

/**
 * [검사 - 도구 목록 응답 종류 response]
 * - ResponseEntity<byte[]>를 돌려주는 도구만 response "file"
 * - JSON(ApiResponse·Void)을 돌려주는 도구는 response 키가 없다
 * - 실제 공용 파일 GET(FileController)도 get_shared_file 로 실린다
 */
@WebMvcTest(controllers = {AiToolCatalogController.class, FileController.class})
@Import({SecurityConfig.class, JwtTokenProvider.class, JwtProperties.class, TokenCookies.class,
        ErrorResponseWriter.class, RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class,
        SensitiveDataMasker.class, GlobalExceptionHandler.class, AiToolCatalogService.class, TokenHashUtil.class,
        AiToolCatalogFileResponseTest.FakeFileController.class})
@TestPropertySource(properties = "app.security.permit-all-paths=/internal/ai/tools")
class AiToolCatalogFileResponseTest {

    private static final String PATH = "/internal/ai/tools";

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    CommonCodeService commonCodeService;

    @MockitoBean
    AuthMemberMapper authMemberMapper;

    @MockitoBean
    FileStore fileStore;

    private static String tool(String name) {
        return "$.data.tools[?(@.name == '" + name + "')]";
    }

    private void givenCodes() {
        CommonCodeSummary summary = new CommonCodeSummary();
        summary.setComCd("C0001");
        summary.setComCdNm("가");
        when(commonCodeService.search(anyString())).thenReturn(List.of(summary));
    }

    @Test
    void 바이트를_돌려주는_도구는_response_file을_싣는다() throws Exception {
        givenCodes();
        String t = tool("file_photo_fake");
        mockMvc.perform(get(PATH))
                .andExpect(jsonPath(t + ".response").value("file"))
                .andExpect(jsonPath(t + ".params.photoSn.in").value("path"));
    }

    @Test
    void JSON을_돌려주는_도구는_response_키가_없다() throws Exception {
        givenCodes();
        mockMvc.perform(get(PATH))
                .andExpect(jsonPath(tool("json_api_fake") + ".name").value("json_api_fake"))
                .andExpect(jsonPath(tool("json_api_fake") + ".response").doesNotExist())
                .andExpect(jsonPath(tool("json_void_fake") + ".name").value("json_void_fake"))
                .andExpect(jsonPath(tool("json_void_fake") + ".response").doesNotExist());
    }

    @Test
    void 도구_수는_넷이다() throws Exception {
        givenCodes();
        mockMvc.perform(get(PATH))
                .andExpect(jsonPath("$.data.tools.length()").value(4));
    }

    @Test
    void 공용_파일_도구는_파일_응답이고_경로_칸만_있다() throws Exception {
        givenCodes();
        String t = tool("get_shared_file");
        mockMvc.perform(get(PATH))
                .andExpect(jsonPath(t + ".kind").value("READ"))
                .andExpect(jsonPath(t + ".domain").value("support"))
                .andExpect(jsonPath(t + ".response").value("file"))
                .andExpect(jsonPath(t + ".call.path").value("/api/files/{atchFileSn}"))
                .andExpect(jsonPath(t + ".params.atchFileSn.in").value("path"))
                .andExpect(jsonPath(t + ".params.*", hasSize(1)));
    }

    @RestController
    static class FakeFileController {

        @AiTool(name = "file_photo_fake", domain = "test", kind = AiToolKind.READ)
        @GetMapping("/test/photos/{photoSn}")
        public ResponseEntity<byte[]> photo(@PathVariable Long photoSn) {
            return ResponseEntity.ok(new byte[0]);
        }

        @AiTool(name = "json_api_fake", domain = "test", kind = AiToolKind.READ)
        @GetMapping("/test/photos/{photoSn}/info")
        public ResponseEntity<ApiResponse<String>> info(@PathVariable Long photoSn) {
            return ResponseEntity.ok(ApiResponse.success("x"));
        }

        @AiTool(name = "json_void_fake", domain = "test", kind = AiToolKind.READ)
        @GetMapping("/test/photos")
        public ResponseEntity<Void> list() {
            return ResponseEntity.ok().build();
        }
    }
}
