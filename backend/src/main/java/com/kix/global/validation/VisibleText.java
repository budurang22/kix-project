package com.kix.global.validation;

import java.util.regex.Pattern;

/**
 * "보이는 글자가 하나라도 있는가"를 판단하는 공통 규칙이다.
 *
 * <p>Bean Validation의 {@code @NotBlank}·정규식 {@code \S}는 ASCII 공백만 공백으로 보고, {@code String.isBlank()}는
 * 유니코드 공백을 공백으로 본다. 기준이 달라서 EM SPACE(U+2003), 전각 공백(U+3000), NBSP(U+00A0), 제로폭 공백(U+200B)만
 * 있는 입력이 요청 검증은 통과하고 도메인 검증에서 걸려 처리되지 않은 예외(500)가 되는 틈이 있었다.
 * 요청 검증({@code @Pattern})과 도메인 검증이 같은 기준을 쓰도록 여기에 모아 둔다.
 */
public final class VisibleText {

    /** ASCII 공백, 구분 문자(\p{Z}), 제어·서식·미할당 문자(\p{C})가 아닌 글자가 하나 이상 있어야 한다. */
    public static final String REGEX = "(?s).*[^\\s\\p{Z}\\p{C}].*";

    private static final Pattern PATTERN = Pattern.compile(REGEX);

    private VisibleText() {
    }

    public static boolean isPresent(String text) {
        return text != null && PATTERN.matcher(text).matches();
    }
}
