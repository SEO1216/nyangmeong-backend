package com.nyangmeong.notification.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * [검사 - 알림 매퍼 XML 조건]
 * - DB에 붙지 않고 SQL 문장만 확인 (docs/convention/test.md)
 * - 안 읽음 우선·최신순 정렬, 건수는 PageHelper (FN-COM-004-05)
 * - 모두 읽음은 본인·미읽음·숨김 기준 안만 (FN-COM-004-17)
 */
class NotificationMapperXmlTest {

    private static final Path XML = Path.of("src/main/resources/mapper/notification/NotificationMapper.xml");

    private static String sql(String id) throws Exception {
        return sql("select", id);
    }

    private static String sql(String tag, String id) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        Element mapper = factory.newDocumentBuilder().parse(XML.toFile()).getDocumentElement();
        NodeList statements = mapper.getElementsByTagName(tag);
        for (int i = 0; i < statements.getLength(); i++) {
            Element statement = (Element) statements.item(i);
            if (id.equals(statement.getAttribute("id"))) {
                return statement.getTextContent().replaceAll("\\s+", " ");
            }
        }
        throw new AssertionError(tag + " 없음: " + id);
    }

    @Test
    void 목록은_읽은_알림이_더_최신이어도_안_읽은_알림을_먼저_준다() throws Exception {
        String sql = sql("selectList");

        assertThat(sql).contains("ORDER BY (PRSL_DT IS NULL) DESC");
        assertThat(sql.indexOf("(PRSL_DT IS NULL) DESC")).isLessThan(sql.indexOf("REG_DT DESC"));
    }

    @Test
    void 목록은_같은_읽음_상태끼리_최신순으로_정렬한다() throws Exception {
        assertThat(sql("selectList"))
                .contains("ORDER BY (PRSL_DT IS NULL) DESC , REG_DT DESC , INAPP_NOTI_SN DESC");
    }

    @Test
    void 목록은_SQL에_LIMIT을_두지_않고_PageHelper가_쪽을_나눈다() throws Exception {
        String sql = sql("selectList");

        assertThat(sql).doesNotContain("LIMIT");
        assertThat(sql.trim()).endsWith("INAPP_NOTI_SN DESC");
    }

    @Test
    void 목록은_7일_경과_숨김과_탭_필터를_그대로_거른다() throws Exception {
        assertThat(sql("selectList")).contains("MBR_SN = #{mbrSn}")
                .contains("AUTO_HIDE_DT > NOW()")
                .contains("NOTI_TYPE_CD IN");
    }

    @Test
    void 모두_읽음은_본인의_숨김_기준_안_미읽음만_읽음_처리한다() throws Exception {
        assertThat(sql("update", "updateReadAll")).contains("SET PRSL_DT = NOW()")
                .contains("MBR_SN = #{mbrSn}")
                .contains("PRSL_DT IS NULL")
                .contains("AUTO_HIDE_DT > NOW()");
    }

    @Test
    void 모두_읽음은_미읽음_개수와_같은_조건을_쓴다() throws Exception {
        String count = sql("countUnread");
        String update = sql("update", "updateReadAll");

        assertThat(count.substring(count.indexOf("WHERE"))).isEqualTo(update.substring(update.indexOf("WHERE")));
    }

    @Test
    void 숨김은_본인의_같은_경로_알림을_읽음_여부와_상관없이_숨김_기준_안에서만_지금으로_바꾼다() throws Exception {
        String sql = sql("update", "updateHideByMvmnPath");

        assertThat(sql).contains("SET AUTO_HIDE_DT = NOW()")
                .contains("MDFCN_DT = NOW()")
                .contains("MBR_SN = #{mbrSn}")
                .contains("MVMN_PATH = #{mvmnPath}")
                .contains("AUTO_HIDE_DT > NOW()")
                .doesNotContain("PRSL_DT");
    }
}
