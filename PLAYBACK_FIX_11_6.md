# MediaShield 11.6 검증 및 설치 안내

MediaShield v11.6 · 재생 테스트 사용 안내

이 파일은 기존 앱과 별도로 설치하는 테스트 버전입니다.
앱 이름: MediaShield 재생 테스트
대상: ARM64 Android 11 이상 (Galaxy S23용 구조)
기존 MediaShield 앱을 삭제할 필요가 없으며, 로그인과 설정은 별개입니다.
원래 서명키를 찾지 못해 기존 앱을 덮어쓰는 업데이트로 만들지는 않았습니다.

사용 방법
1. MediaShield_v11.6_Playback_Test.apk를 휴대폰에서 열어 설치합니다.
2. ‘MediaShield 재생 테스트’를 열고 확인할 사이트로 이동합니다.
3. 영상이 00:00에서 멈추면 주소창 아래 ‘재생 안 될 때’를 누릅니다.
4. ‘재생 허용·새로고침’을 선택한 뒤 영상의 재생 버튼을 누릅니다.
   이 과정에서 페이지와 재생 위치가 초기화되고, 불러오는 동안 광고도 재생될 수 있습니다.
   로드가 끝나면 자동 재생 기본 설정을 복원합니다.
5. 계속 멈추면 같은 메뉴의 ‘호환 엔진으로 열기’를 선택합니다.
   확인 창에서 ‘호환 엔진 시작’을 누르고, 페이지가 열리면 영상 안의 재생 버튼을 누릅니다.
   호환 엔진은 로그인이 별도이며 미디어 감지·다운로드는 기본 화면에서만 지원됩니다.

수정 사항
- WebView의 재생 허용 적용 시점을 수정했습니다.
- 다음 페이지에 자동 재생 허용이 남는 문제를 수정했습니다.
- 페이지의 영상 조작 버튼을 강제로 덧붙이던 처리를 제거했습니다.
- 반복 팝업 차단 알림을 화면을 가리지 않는 상태 안내로 바꿨습니다.
- 재생 요청과 실제 영상 시간 진행을 구분해 표시합니다.
- 쿠키 기본 설정과 영상 호환 예외를 구분해 표시합니다.

검증 결과
Android 35 에뮬레이터에서 합성 영상 재생 검사 3개와 UI 회귀 검사가 통과했습니다.
검증 상세는 Playback_Validation.txt에 있습니다.
Galaxy S23에서 해당 사이트의 실제 재생 여부는 아직 확인하지 못했습니다.
Google Play Protect 승인 또는 경고 해소를 확인한 버전은 아닙니다.
Protect 경고가 다시 나오면 경고 화면 전체를 보내주세요. 경고를 끄는 방식으로 해결하지 않았습니다.

## 재현 및 수정 근거

첫 실제 재생 검사에서 readyState=4/error=0인 영상의 play()가 NotAllowedError로 거부되었습니다. 재생 허용 설정을 영상 생성 뒤 변경하는 방식은 실패했습니다. 허용 후 새로고침하는 방식으로 재생은 가능해졌으나, 다음 페이지의 audible autoplay 검사에서 허용이 이어지는 문제를 발견했습니다. 페이지 로드 완료 및 허용된 메인 프레임 이동 시 기본 정책을 복원하도록 수정했고 최종 3개 테스트 모두 통과했습니다.

## 검증 기록

```
MediaShield v11.6 playback trial validation
Date: 2026-12-03 (Asia/Seoul)
Source commit: e0e254fcf683e26f1d03437acd0e5ac53d5d73bb
Device test run: https://github.com/sinsun0373-glitch/MediaShield-Browser-Android/actions/runs/47015608431
ARM64 build run: https://github.com/sinsun0373-glitch/MediaShield-Browser-Android/actions/runs/47015608576

Android 35 x86_64 emulator, synthetic H264/AAC video:
PASS - sameOriginIframeAndBrokenMediaAreHandled
PASS - webViewNativePlayAdvancesAndPauseStops
PASS - geckoUserTapDecodesVideo
OK (3 tests)
Device suites: UI=0, playback=0

UI checks: launch, menus, playback help, download input persistence, diagnostics, rotation, internal Gecko HTTPS load, return to WebView, no observed app crash.
Core Java regression tests and static security policy checks passed.
ARM64 preview: distinct applicationId com.example.privacymediabrowser.preview, non-debuggable, APK v2 signature verified.
APK SHA256: 70c66b3a2228d4e1bd204ede8fd9b364196718b2e6f4255f6c13a2a5c20a972f
APK bytes: 206658706

Limits: Emulator tests are not Galaxy S23 target-site playback tests. Target-site availability, DRM, cross-origin player behavior, and Google Play Protect approval are not verified.
The temporary test signature cannot update the original personal app.
```

배포용 APK는 임시 테스트 서명을 사용하는 별도 앱이며 원래 개인 서명을 재생성하지 않았습니다. 원래 앱의 업데이트는 보관된 원래 서명키가 확보되어야 가능합니다.
