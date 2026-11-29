package com.kix.global.validation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** DB 없이 실행되는 공통 "보이는 글자" 규칙 테스트. */
class VisibleTextTest {

    private static final List<String> PRESENT = List.of(
            "a", "좋아요", "  안녕  ", "안녕　하세요", "😀", "a\n", " 글자 ");

    private static final List<String> ABSENT = List.of(
            "", " ", "\t\n", " ", "　", " ", "​", "​  　", "\u0000", " ");

    @Test
    @DisplayName("보이는 글자가 하나라도 있으면 true이다")
    void presentTexts() {
        for (String text : PRESENT) {
            assertThat(VisibleText.isPresent(text)).as("'%s'", text).isTrue();
        }
    }

    @Test
    @DisplayName("null과 공백·구분 문자·제어·서식 문자뿐이면 false이다 (EM SPACE, 전각 공백, NBSP, 제로폭 공백 포함)")
    void absentTexts() {
        assertThat(VisibleText.isPresent(null)).isFalse();
        for (String text : ABSENT) {
            assertThat(VisibleText.isPresent(text)).as("U+%04X...", text.isEmpty() ? 0 : text.codePointAt(0)).isFalse();
        }
    }

    @Test
    @DisplayName("요청 검증용 정규식(REGEX)과 isPresent는 모든 입력에서 같은 결과를 낸다")
    void regexAndMethodAgree() {
        Pattern pattern = Pattern.compile(VisibleText.REGEX);
        for (String text : List.of("a", "좋아요", "😀", "", " ", " ", "　", " ", "​", "\u0000", "\n")) {
            assertThat(pattern.matcher(text).matches()).as("U+%04X...", text.isEmpty() ? 0 : text.codePointAt(0))
                    .isEqualTo(VisibleText.isPresent(text));
        }
    }

    @Test
    @DisplayName("기존 검증이 어긋났던 이유: ASCII 기준 정규식은 EM SPACE를 글자로 보지만 String.isBlank()는 공백으로 본다")
    void whyTheOldChecksDisagreed() {
        assertThat(" ".matches("(?s).*\\S.*")).as("기존 @Pattern(\\S)은 통과시킨다").isTrue();
        assertThat(" ".isBlank()).as("기존 도메인 isBlank()는 공백으로 본다").isTrue();
        assertThat(VisibleText.isPresent(" ")).as("새 규칙은 둘 다 막는다").isFalse();
    }
}
