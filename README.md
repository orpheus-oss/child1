# 🧩 슬라이딩 퍼즐 앱

사진을 4×4로 조각낸 슬라이딩 퍼즐 안드로이드 게임입니다.

## 📱 APK 다운로드 방법

1. 이 저장소를 **GitHub에 Push**
2. **Actions** 탭 클릭
3. 최신 빌드 실행 클릭
4. 하단 **Artifacts** 섹션에서 `sliding-puzzle-debug-apk` 다운로드
5. 안드로이드 폰에서 설치:
   - 설정 → 보안 → **알 수 없는 출처 앱 설치** 허용
   - 다운로드한 APK 파일 실행

## 🎮 게임 방법

- 타일을 **터치**해서 빈 칸 방향으로 밀기
- 같은 행/열에 있으면 **연속 슬라이드** 가능
- **💡 힌트** 버튼: 움직일 수 있는 타일 강조
- **🔀 섞기** 버튼: 새 게임 시작
- 사진을 원래대로 맞추면 완성! 🎉

## 🔨 GitHub Actions 빌드

Push 할 때마다 자동으로 Debug APK가 빌드됩니다.

```
.github/workflows/build.yml  ← 빌드 워크플로우
```

## 📁 프로젝트 구조

```
child1/
├── app/src/main/
│   ├── assets/child.jpg          ← 퍼즐 이미지
│   ├── java/com/puzzle/sliding/
│   │   ├── MainActivity.kt       ← 메인 화면
│   │   └── PuzzleView.kt         ← 퍼즐 로직
│   └── res/layout/activity_main.xml
├── .github/workflows/build.yml   ← GitHub Actions
└── README.md
```
