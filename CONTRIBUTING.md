# Contributing to ScanGet

Thanks for your interest in ScanGet! It is a fork of
[FairScan](https://github.com/pynicolas/FairScan) that adds a document library and more control over
each page. It is maintained by one person in their free time, so answers may take a while.

## ScanGet or FairScan?

The two projects are independent and have different goals. FairScan is kept simple on purpose, while
ScanGet adds features that do not fit there.

- Problems and ideas about ScanGet belong here, even if you are not sure where they come from.
  Please do not report them to FairScan.
- If you can reproduce a problem in FairScan too, say so in the issue: the fix may belong there, and
  ScanGet will get it with the next update from FairScan.

## Issues

[Open an issue](https://github.com/gmag11/ScanGet/issues) and describe:

- what you were doing, what you expected and what happened
- the version of ScanGet (in the About screen), your phone and its Android version

For a new feature, explain the problem you want to solve and when you run into it, not only the
solution you have in mind.

**If a page is badly detected or processed**, the original photo helps much more than a screenshot.
Use "Report a problem with last captured image" in the About screen to send it by email, or attach it
to the issue. Issues are public: do not attach documents with personal data.

## Pull requests

- Open an issue before starting any significant work, so that we can agree on it first.
- Keep each pull request small and about one thing, and send it to the `gmag11` branch.
- Add or update tests when you change how something behaves.
- Start every new Kotlin file with the license header in [LICENSE_HEADER](LICENSE_HEADER).
- Write commit messages like `feat(library): add document search` (see
  [Conventional Commits](https://www.conventionalcommits.org/)).

Before sending it, check that this passes, as it also runs on each pull request:

```bash
./gradlew license
```

```bash
./gradlew :app:testDebugUnitTest :imageprocessing:test :evaluation:classes
```

The behavior of the main features is described in [openspec/specs](openspec/specs).

## Translations

ScanGet has texts of its own that FairScan's translations do not include. To translate them, send a
pull request with the changes to `app/src/main/res/values-<language>/strings.xml`. Texts without a
translation are shown in English.

## License

By contributing, you agree that your contribution is licensed under the [GNU GPLv3](LICENSE), like the
rest of the project.
