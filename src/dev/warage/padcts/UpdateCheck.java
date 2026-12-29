// SPDX-License-Identifier: GPL-3.0-only
// PadCTS v1.3.10 — 업데이트 확인 한 번의 전체 시간 예산(16초)·홉별 남은 예산 축소 규칙 (순수 Java, Android 의존 없음).
package dev.warage.padcts;

/**
 * v1.3.10 (SmoothOS v0.4.8 · PayCal v0.5.4 · NextStop v0.1.29 cross-patch): 업데이트 확인 한 번의
 * <b>전체 벽시계 예산</b>을 한 곳에서 정한다.
 *
 * <p>왜: v1.3.9까지 {@link AppUpdater#fetchLatest()}는 API 경로(최대 5홉 × connect/read 8초)가
 * 끝난 뒤 웹 폴백 경로(connect/read 8초)까지 이어져, 응답 없는 망에서 확인 한 번이 최악 80초
 * 이상까지 늘어질 수 있었다. 이제 확인은 {@link #TOTAL_MS}(16초) 마감 시각 하나를 {@link AppUpdater}
 * 에 넘기고, 홉마다 {@link #hopTimeout(int, long, long)}로 {@code min(설정값, 남은 예산)}을
 * 제한 시간으로 주며, 예산이 떨어지면 연결을 열기 전에 {@code timeout}으로 멈춘다(예산 0을
 * {@code setConnectTimeout(0)}에 넘기면 <b>무한 대기</b>가 되므로 호출자가 0을 먼저 거른다).
 * 응답 본문 읽기도 읽기 사이마다 예산을 확인한다.
 *
 * <p>이 클래스는 Android 의존이 없어 데스크톱 JVM 테스트가 모든 경계를 고정한다.
 */
public final class UpdateCheck {
  private UpdateCheck() {}

  /** v1.3.10: 확인 한 번(API 시도 + 웹 폴백)의 전체 시간 예산(ms) — 16초. */
  public static final int TOTAL_MS = 16000;
  /** v1.3.10: 마감 없음(테스트·단발 호출에서 예전 홉 타임아웃을 그대로 쓸 때). */
  public static final long NO_DEADLINE = Long.MAX_VALUE;

  /** v1.3.10: {@code startNanos}에서 시작한 확인의 단조 시계 마감 — 덧셈이 넘치지 않게 클램프. */
  public static long deadline(long startNanos) {
    final long add = TOTAL_MS * 1_000_000L;
    return startNanos > Long.MAX_VALUE - add ? Long.MAX_VALUE : startNanos + add;
  }

  /**
   * v1.3.10: {@code deadlineNanos}까지 남은 밀리초(0 이하로 내려가지 않음). 마감이
   * {@link #NO_DEADLINE}이거나 뺄셈이 넘치면 사실상 무제한으로 보고 아주 큰 값을 돌려준다.
   */
  public static long remainingMs(long deadlineNanos, long nowNanos) {
    if (deadlineNanos == NO_DEADLINE) return Long.MAX_VALUE / 4;
    final long left = deadlineNanos - nowNanos;
    if (left <= 0L) {
      // deadline > now 인데 뺄셈이 음수로 넘쳤다면 예산이 남은 것으로 본다.
      if (deadlineNanos > nowNanos) return Long.MAX_VALUE / 4;
      return 0L;
    }
    return left / 1_000_000L;
  }

/**
   * v1.3.10: 남은 예산이 없으면(지났으면) true. 나노초 단위로 정확히 판단해 마감 1나노초 전은
   * 아직 지나지 않은 것으로 본다(홉 제한 시간은 {@link #hopTimeout}이 1 ms로 올림).
   */
  public static boolean expired(long deadlineNanos, long nowNanos) {
    if (deadlineNanos == NO_DEADLINE) return false;
    final long left = deadlineNanos - nowNanos;
    if (left > 0L) return false;
    if (left == 0L) return true;
    // left < 0: genuinely past, or subtraction overflow (deadline > now = budget still left).
    return !(deadlineNanos > nowNanos);
  }

  /**
   * v1.3.10: 한 홉의 타임아웃 — {@code wait}를 남은 예산으로 축소한다. 예산이 다했으면 0,
   * 남은 시간이 1ms 미만이어도 1ms(예산 0을 무한 대기로 넘기지 않도록 호출자는 0이면 연결을
   * 열지 않는다)로 올림한다.
   */
  public static int hopTimeout(int wait, long deadlineNanos, long nowNanos) {
    if (wait <= 0) return 0;
    if (deadlineNanos == NO_DEADLINE) return wait;
    final long leftNanos = deadlineNanos - nowNanos;
    if (leftNanos <= 0L) {
      // deadline > now 이면 뺄셈 넘침 — 예산이 남은 것으로 보고 설정값을 그대로 쓴다.
      return deadlineNanos > nowNanos ? wait : 0;
    }
    // v1.3.10 audit: 올림 나눗셈을 몫과 나머지로 계산해 leftNanos + 999999 오버플로를 막는다
    // (마감이 Long.MAX_VALUE에 가까우면 예전 식은 음수로 넘쳐 1ms로 잘못 축소했다).
    final long leftMs = leftNanos / 1_000_000L + (leftNanos % 1_000_000L == 0L ? 0L : 1L);
    if (leftMs <= 0L) return 1;
    return (int) Math.max(1L, Math.min(wait, Math.min(leftMs, Integer.MAX_VALUE)));
  }
}
