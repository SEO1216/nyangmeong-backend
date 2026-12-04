package com.nyangmeong.global.aitool;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * [AI 매니저 도구 1건]
 * - params 키 : 경로 변수·쿼리·요청 본문 칸 이름(camelCase)
 * - response : 응답 종류. 파일(사진 등 바이트)을 돌려주는 도구만 "file", 그 밖은 키째 없음(JSON 응답)
 */
public record AiToolResponse(String name, String domain, AiToolKind kind, Call call, Map<String, Param> params,
        List<Rule> rules, @JsonInclude(JsonInclude.Include.NON_NULL) String response) {

    /** 파일 응답 */
    public static final String RESPONSE_FILE = "file";

    /** 호출 경로 : contentType은 multipart 요청일 때만 */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Call(String method, String path, String contentType) {
    }

    /**
     * 칸
     * - items : type이 array일 때 한 줄의 칸들, minItems : 최소 줄 수
     * - generated : 실행하는 쪽이 만드는 값(예: uuid)
     * - itemType : type이 array이고 한 줄이 값 하나(번호·값 목록)일 때 그 값의 타입(long·int·string)
     * - values : 고를 수 있는 값(Java enum 상수 이름, 선언 순서). enum 칸이나 enum 목록 칸일 때만
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Param(@JsonProperty("in") String location, String type, String group, Boolean required,
            Integer minLength, Integer maxLength, Long min, Long max, Boolean positive, String pattern,
            Integer precision, Integer scale, List<Code> codes, Integer minItems, String generated,
            Map<String, Param> items, String itemType, List<String> values) {

        /**
         * 코드 값을 뺀 칸
         */
        public Param withoutCodes() {
            return new Param(location, type, group, required, minLength, maxLength, min, max, positive, pattern,
                    precision, scale, null, minItems, generated, items, itemType, values);
        }

        /**
         * 코드 값을 붙인 칸
         */
        public Param withCodes(List<Code> codes) {
            return new Param(location, type, group, required, minLength, maxLength, min, max, positive, pattern,
                    precision, scale, codes, minItems, generated, items, itemType, values);
        }

        /**
         * 줄 칸을 바꾼 칸
         */
        public Param withItems(Map<String, Param> items) {
            return new Param(location, type, group, required, minLength, maxLength, min, max, positive, pattern,
                    precision, scale, codes, minItems, generated, items, itemType, values);
        }
    }

    /** 공통코드 값 */
    public record Code(String cd, String nm) {
    }

    /** 규칙 */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Rule(RequiredIf requiredIf, List<String> oneOf) {
    }

    /** 조건부 필수 */
    public record RequiredIf(String field, String when, String equals) {
    }
}
