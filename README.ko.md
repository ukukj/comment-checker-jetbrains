# Comment Checker (JetBrains IDE 플러그인)

[English](README.md) · 한국어

Commit 창에 **Comments** 탭을 붙인다. Commit 창에 오른 파일(Changes·Unversioned Files)에서 바뀐 줄에 걸친 주석만 모아 파일 → 클래스 → 메서드 순으로 보여준다.

![Comments 탭](docs/comments-tab.png)

지워진 주석도 목록에 나오고 Diff 로 열린다.

![지워진 주석의 Diff](docs/diff.png)

## 지원 범위

- IDE: IntelliJ IDEA, PyCharm 등 JetBrains IDE 2025.1 이상.
- 화면 언어: IDE 언어를 따름. 한국어 언어팩을 켠 IDE 는 한국어, 그 밖에는 영어.
- 언어: 언어 플러그인이 설치된 언어는 모두. 그 플러그인이 주석으로 인식하는 것은 소스 코드든 빌드 스크립트·CI 워크플로·설정 파일이든 다 잡는다.
- 언어 플러그인 없이(색만 입혀서) 열리는 파일은 확인하지 않는다. "언어 플러그인이 없어 확인 못 한 파일" 묶음에 따로 보여서 주석이 없는 파일과 헷갈리지 않는다.

## 설치

Settings → Plugins → Marketplace 에서 **Comment Checker** 를 검색해 설치한다. [JetBrains Marketplace 페이지](https://plugins.jetbrains.com/plugin/36103-comment-checker)에도 있다.

zip 으로 설치하려면 [Releases](https://github.com/ukukj/comment-checker-jetbrains/releases)에서 받거나 직접 빌드한다.

```bash
./gradlew buildPlugin    # JDK 21 필요 (JAVA_HOME)
```

`build/distributions/comment-checker-jetbrains-<version>.zip` 을 Settings → Plugins → ⚙ → **Install Plugin from Disk…** 로 설치한다.

## 쓰는 법

- Commit 창(⌘0) 위쪽 탭 줄의 **Comments**.
- Commit 창에서 파일을 우클릭 → **바뀐 주석 보기**(영어 IDE 는 Show Changed Comments)로 그 파일 위치로 바로 간다.
- 더블클릭·Enter·F4: 그 줄로 이동. 삭제된 주석은 현재 파일에 없으니 Diff 를 연다.
- 우클릭 → Diff 보기.
- 툴바: 새로고침, 펼치기/접기, 클래스·메서드로 묶기(끄면 파일 아래 목록), 주석 종류 필터, 선택하면 바로 이동(autoscroll).

표시

| 표시 | 뜻 |
|---|---|
| `+` | 새로 쓴 주석 |
| `~` | 일부 줄이 바뀌었거나, 같은 변경 구간에서 문구가 바뀐 주석. 툴팁에 이전 문구 |
| `−` | 지워진 주석. "삭제된 주석" 묶음 아래 기준 버전 위치로 |

## 판정 규칙

- 대상 파일: Commit 창에 보이는 파일 전부(Changes·Unversioned Files). git 에서 새 파일은 `git add` 전까지 Unversioned 라 빼면 새 파일 주석이 다 빠진다. .gitignore 에 든 파일은 안 본다.
- 바뀐 줄: Commit 창과 같은 기준(HEAD ↔ 작업본). 저장 안 한 편집도 포함. Unversioned 파일은 전체가 새 줄.
- 주인 선언
  - 선언 바로 위 주석(빈 줄 없이)은 그 선언. 문서 주석 포함.
  - 코드 뒤 같은 줄의 꼬리 주석은 그 줄에서 끝나는 선언.
  - 나머지는 감싸는 선언. 함수 안의 매개변수·지역 변수·람다·콜백·익명 클래스는 선언으로 치지 않는다.
- 코드만 바뀌고 주석 문구가 같으면(꼬리 주석, 들여쓰기 변경) 표시하지 않는다.

## 알려진 한계

- 비교 기준은 HEAD ↔ 작업본뿐. 브랜치 전체(예: `dev` 이후 커밋분)는 안 된다.
- .gitignore 에 안 넣은 생성 파일·임시 파일도 Unversioned 로 잡혀 목록에 섞인다. 거르려면 .gitignore 에 넣는다.
- 선언은 언어 플러그인에서 읽어서 언어마다 묶이는 모양이 조금씩 다를 수 있다.
  - 다른 파일 형식 안에 들어간 코드(마크업 안 스크립트 등)는 바깥 파일의 구조로 묶인다.
  - 언어 플러그인이 선언을 내주지 않는 경우(일부 스크립트 파일 등)는 주석이 파일 바로 아래에 붙는다.
- 1MB 넘는 파일은 건너뛴다.

## 개발

```bash
./gradlew test              # 판정 로직 테스트. IntelliJ IDEA 2025.1.7.2 에서 돌림
./gradlew test -PrecentIde  # 같은 테스트를 설치된 IntelliJ 로 빌드해서. Python 플러그인 경로가 다르면 -PpythonPlugin=<경로>. Go 테스트는 여기서만 돌고 Go 플러그인이 없으면 빠짐(-PgoPlugin=<경로> -PgoTemplatePlugin=<경로>)
./gradlew verifyPlugin                 # 마켓 심사 도구로 IntelliJ IDEA 2025.1(첫 릴리스)·설치된 IntelliJ 대상 검증
./gradlew verifyPlugin -PverifyPyCharm  # PyCharm 2025.1·2026.1 도 검증 (처음 한 번 PyCharm 을 내려받음)
./gradlew runIde     # 샌드박스 IntelliJ IDEA 2025.1.7.2 로 띄워 보기 (설치된 IntelliJ 는 -PrecentIde)
# 실제 저장소의 변경으로 패널을 PNG 로 그려 보기 (IDE 창 없이)
./gradlew test --tests '*PanelSnapshotTest*' --rerun -PsnapshotRepo=<저장소> -PsnapshotBase=dev -PsnapshotOut=/tmp/panel.png
```

지원 하한은 2025.1 이다. IntelliJ IDEA 2025.1.7.2 로 빌드해서 2025.2 이후에 생긴 API 를 쓴 코드는 컴파일에서 걸린다. 2025.1.x 업데이트에서 생긴 API 는 컴파일을 통과하고, 2025.1 첫 릴리스를 검증하는 `verifyPlugin` 에서만 걸린다. 두 IDE 다 처음 한 번 내려받는다. `-PrecentIde` 와 `verifyPlugin` 의 두 번째 대상은 `/Applications/IntelliJ IDEA.app` 을 쓴다. 다른 위치면 `-PlocalIde=<경로>`. 설치된 IDE 가 없으면(CI 등) IntelliJ IDEA 2026.1 을 내려받는다. `-PrecentIde` 와 같이 쓰면 `buildPlugin` 과 그 zip 을 쓰는 태스크(`verifyPlugin`, `signPlugin`, `publishPlugin`)는 컴파일 전에 멈춰서 배포용 zip 은 늘 2025.1 빌드에서 나온다.

## 라이선스

MIT. [LICENSE](LICENSE) 참고.
