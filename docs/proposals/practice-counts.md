# 제스처 연습의 전체 판정과 최근 6건을 구분하기

우선순위 높음 · 구현 난이도 낮음 · [조사 기준 ca35533](https://github.com/WaraGe/PadCTS/commit/ca35533a1314623ebf274218e84f0df26d8f5279)

30초 연습에서 판정이 6건을 넘으면 종료 문구의 총건수와 수락·무시 합계가 달라진다. 실제 호출 없이도 연습 결과를 신뢰할 수 있도록 전체 건수와 화면에 남긴 행 수를 분리한다.

## 현재 동작과 근거

- [Practice.java L884–925](https://github.com/WaraGe/PadCTS/blob/ca35533a1314623ebf274218e84f0df26d8f5279/src/dev/warage/padcts/Practice.java#L884-L925) Log.add는 표시 행 수를 MAX_ROWS로 제한하지만 accepted와 ignored는 계속 더한다.
- [MainActivity.java L1443–1470](https://github.com/WaraGe/PadCTS/blob/ca35533a1314623ebf274218e84f0df26d8f5279/src/dev/warage/padcts/MainActivity.java#L1443-L1470) 최근 행을 렌더링한 뒤 종료 문구의 총계에도 size()를 전달한다.
- [Lang.java L643–644](https://github.com/WaraGe/PadCTS/blob/ca35533a1314623ebf274218e84f0df26d8f5279/src/dev/warage/padcts/Lang.java#L643-L644) 일반 종료와 시간 종료 모두 첫 인수가 전체 판정 수로 읽힌다.

로컬 JVM에서 실제 Log 본문과 수락 여부만 주는 모의 Verdict로 8건을 넣었다. size=6, accepted=5, ignored=3이었다. 기기 화면과 실제 제스처는 시험하지 않았다.

## 비교 자료에서 가져올 점

TalkBack의 제스처 연습처럼 입력을 안전하게 확인하는 흐름이 유용하다. PadCTS에는 이미 연습과 수동 비교가 있으므로 집계와 안내만 손본다. 기존 #1의 진단 기능을 다시 만들 필요가 없다.

## 구현 제안

1. Log에 전체 판정 수를 돌려주는 메서드를 추가한다. size()는 행 순회와 callableIndex용으로 보존한다.
2. 두 종료 문구의 첫 인수만 totalCount()로 교체한다. 초과 시 목록 제목에 ‘전체 8건 중 최근 6건’을 각 언어로 표현한다.
3. 종료 결과만 한 번 읽히게 한다. 초 단위 카운트다운을 실시간 낭독하지 않는다. 원시 로그 저장, 추가 권한, 자동 호출은 필요 없다.

아래는 검토용 예시다. 실제 적용 전 최신 브랜치의 호출부와 타입을 다시 확인한다.

```java
// Practice.Log
public int totalCount() {
  return acceptedCount() + ignoredCount();
}
// 종료 요약에만 totalCount() 사용. row(i)의 상한은 size() 유지.
```

## 다음 구현에서 확인할 조건

- [ ] 0·1·6·7·8건에서 총계는 항상 수락 + 무시, 표시 수는 min(총계, 6)이다.
- [ ] 수동 종료와 시간 만료 양쪽에서 5+3=8을 읽는다. clear 후 세 값이 0이고 null 입력은 무시한다.
- [ ] 최근 호출 가능 판정 선택과 기존 실제 호출 0회 안내가 유지된다.

## 참고 자료

- [Google TalkBack의 연습 기능](https://support.google.com/accessibility/android/answer/6006589/learn-about-talkback-settings)
- [Android View 접근성 실시간 영역](https://developer.android.com/reference/android/view/View#ACCESSIBILITY_LIVE_REGION_POLITE)

이 PR에는 조사 문서 한 개만 포함한다. 예시는 직접 작성했으며 외부 소스나 바이너리를 가져오지 않았다. 제품에 적용하거나 배포하지 않았다.
