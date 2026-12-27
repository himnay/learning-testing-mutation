# <span style="color:hsl(74,80%,40%)">Mutation Testing with PITest</span>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/hcoles/pitest-site/gh-pages/images/pit-white-150x152.png">
  <img src="https://raw.githubusercontent.com/hcoles/pitest-site/gh-pages/images/pit-black-150x152.png" alt="PIT (pitest.org)" width="90"/>
</picture>

A small Maven project that shows how to test your tests. It has a handful of plain Java classes
(a calculator, a stock counter, a bank account, a discount service), their JUnit tests, and
[PITest](https://pitest.org) (PIT for short), the mutation testing tool for Java.

On the current code, PIT makes 324 small changes and the 180 tests notice 308 of them (95%).
This page explains what that sentence means, follows one unnoticed change until a new test catches
it, and accounts for the 16 that are left.

<a id="table-of-contents"></a>
## <span style="color:hsl(355,80%,58%)"><a name="h-00-table-of-contents"><img src="images/icons/heading/README/00-table-of-contents.svg" height="36" align="middle" alt="Table of Contents"></a></span>

1. 🧬 [What is mutation testing?](#1-what-is-mutation-testing)
2. 🔎 [One mutant, from survived to killed](#2-one-mutant-from-survived-to-killed)
   - 2.1 [A test can also pass for the wrong reason](#21-a-test-can-also-pass-for-the-wrong-reason)
3. 📊 [How do you read the report?](#3-how-do-you-read-the-report)
4. 🧪 [Which tests kill which mutants?](#4-which-tests-kill-which-mutants)
5. 🧟 [The 16 mutants that stay alive](#5-the-16-mutants-that-stay-alive)
6. 🚀 [How do you run it?](#6-how-do-you-run-it)
7. 🏗️ [What is in the project?](#7-what-is-in-the-project)
8. 🔨 [How is the build set up?](#8-how-is-the-build-set-up)
9. 📚 [References](#9-references)

<a id="1-what-is-mutation-testing"></a>
## <span style="color:hsl(132,80%,58%)">1. 🧬 <a name="h-01-what-is-mutation-testing"><img src="images/icons/heading/README/01-what-is-mutation-testing.svg" height="36" align="middle" alt="What is mutation testing?"></a></span>

Line coverage tells you which lines your tests *run*. It does not tell you whether the tests would
*notice* if those lines were wrong. A test without a single assertion can reach 100% line coverage.

Mutation testing checks the second question directly: break the code on purpose, a little at a time,
and see whether a test fails.

1. PIT makes one small change in the compiled code, for example `>` becomes `>=`, or a returned
   value becomes `0`. The changed version is called a **mutant**, and the rule that made the change
   is called a **mutator**.
2. It runs the tests that cover the changed line.
3. It records the result, throws the mutant away and makes the next one.

<img src="images/diagrams/readme-01-what-is-mutation-testing.jpg" width="610" alt="What is mutation testing?">

<img src="images/tables/README/what-is-mutation-testing.webp" width="700" alt="Table: What is mutation testing? (KILLED, SURVIVED, NO_COVERAGE)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: What is mutation testing? -->
| Result          | Meaning                                                                     |
|-----------------|-----------------------------------------------------------------------------|
| **KILLED**      | At least one test failed. The tests protect this piece of behaviour.        |
| **SURVIVED**    | Every test still passed. The line runs, but nothing checks this part of it. |
| **NO_COVERAGE** | No test runs the line at all.                                               |

</details>

<a id="2-one-mutant-from-survived-to-killed"></a>
## <span style="color:hsl(270,80%,58%)">2. 🔎 <a name="h-02-one-mutant-from-survived-to-killed"><img src="images/icons/heading/README/02-one-mutant-from-survived-to-killed.svg" height="36" align="middle" alt="One mutant, from survived to killed"></a></span>

`FlatDiscount` takes a fixed amount off a price and never goes below zero:

```java
double discounted = originalPrice - discountAmount;
return discounted < 0 ? 0 : discounted;
```

Its tests looked complete. They covered a normal discount, a discount equal to the price, one larger
than the price, and no discount at all. Every line was covered, yet PIT reported this for the
`return` line:

```text
Substituted 0.0 with 1.0 → SURVIVED
```

PIT had turned `discounted < 0` into `discounted < 1`, and all tests still passed. To see why, ask
which input makes the two versions behave differently:

<img src="images/tables/README/one-mutant-from-survived-to-killed.webp" width="860" alt="Table: One mutant, from survived to killed (50, 50, 50, 50)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: One mutant, from survived to killed -->
| Price | Discount | Correct code | Mutant (`< 1`) | In the tests? |
|------:|---------:|-------------:|---------------:|---------------|
|    50 |       10 |           40 |             40 | yes           |
|    50 |       50 |            0 |              0 | yes           |
|    50 |       60 |            0 |              0 | yes           |
|    50 |     49.5 |      **0.5** |          **0** | **no**        |

</details>

Only a final price between 0 and 1 tells them apart, and no test had one. A shop with that bug would
give away everything that costs less than 1. The missing test is one more row in
[`TestDiscountService`](src/test/java/com/org/service/TestDiscountService.java):

```java
"49.5, 50.0,  0.5",    // a price between 0 and 1 — kills INLINE_CONSTS (< 0 vs < 1)
```

Against the mutant, that row fails with `expected: <0.5> but was: <0.0>`. On the next run PIT reports:

```text
Substituted 0.0 with 1.0 → KILLED
```

This is the working method for every survivor: find an input for which the original and the mutant
give different answers, then assert the correct one. If no such input exists, no test can help
([section 5](#5-the-16-mutants-that-stay-alive)).

<a id="21-a-test-can-also-pass-for-the-wrong-reason"></a>
### <span style="color:hsl(47,80%,50%)">2.1 A test can also pass for the wrong reason</span>

`DiscountStrategyFactory` had a survivor that points at a weak test, not a missing one. The mutant made
the factory return a `PercentageDiscount` whatever type was asked for, and the test for the `FLAT` type
did not notice. It took 10 off a price of 100, and 10% of 100 is also 10. With a price of 50 the two
differ (40 against 45), so that is what the test uses now.

Four more survivors were closed in the same way:

<img src="images/tables/README/four-more-survivors-were-closed-in-the-same-way.webp" width="700" alt="Table: Four more survivors were closed in the same way (DiscountService: price check &lt; 0 becomes &lt;= 0, DiscountService: price check &lt; 0 becomes &lt; 1, BankAccount.withdraw: amount check &lt;= 0 becomes &lt;= 1, …)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Four more survivors were closed in the same way -->
| Mutant that survived                                                        | Test that kills it now                            |
|-----------------------------------------------------------------------------|---------------------------------------------------|
| `DiscountService`: price check `< 0` becomes `<= 0`                         | A price of exactly 0 is allowed                   |
| `DiscountService`: price check `< 0` becomes `< 1`                          | The same test                                     |
| `BankAccount.withdraw`: amount check `<= 0` becomes `<= 1`                  | Withdrawing 0.5 works                             |
| `BankAccount.withdraw`: the available amount in the error message becomes 0 | The test now checks the message, not just the type |

</details>

<a id="3-how-do-you-read-the-report"></a>
## <span style="color:hsl(185,80%,58%)">3. 📊 <a name="h-03-how-do-you-read-the-report"><img src="images/icons/heading/README/03-how-do-you-read-the-report.svg" height="36" align="middle" alt="How do you read the report?"></a></span>

After a run, open `target/pit-reports/index.html`. The first page is the summary:

<p align="center">
  <img src="image/pit-report-summary.png" alt="PIT report summary: 9 classes, line coverage 134/138 (97%), mutation coverage 308/324 (95%), test strength 308/317 (97%), broken down by package" width="620"/>
</p>

<img src="images/tables/README/how-do-you-read-the-report.webp" width="700" alt="Table: How do you read the report? (Line coverage, Mutation coverage, Test strength)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: How do you read the report? -->
| Number                | How it is calculated                        | This project     |
|-----------------------|---------------------------------------------|------------------|
| **Line coverage**     | Lines run by tests ÷ all lines              | 134 of 138 (97%) |
| **Mutation coverage** | Killed mutants ÷ all mutants                | 308 of 324 (95%) |
| **Test strength**     | Killed mutants ÷ mutants that a test reaches | 308 of 317 (97%) |

</details>

Test strength leaves out the 7 mutants on code that no test runs. Low mutation coverage with high test
strength therefore means "write tests for the untested code". Low test strength means "the tests you
have check too little".

Click through to a class to see the mutants themselves. The number beside a line is how many mutants
PIT made there, and the list below the code says what each one was and how it ended:

<p align="center">
  <img src="image/pit-report-class.png" alt="PIT class report for PercentageDiscount: covered lines in green with the number of mutants per line, and the list of mutants on line 8, all KILLED" width="620"/>
</p>

<a id="4-which-tests-kill-which-mutants"></a>
## <span style="color:hsl(322,80%,58%)">4. 🧪 <a name="h-04-which-tests-kill-which-mutants"><img src="images/icons/heading/README/04-which-tests-kill-which-mutants.svg" height="36" align="middle" alt="Which tests kill which mutants?"></a></span>

Each mutator asks for a certain kind of test. The examples are from this repo:

<img src="images/tables/README/each-mutator-asks-for-a-certain-kind-of-test-the-e.webp" width="860" alt="Table: Each mutator asks for a certain kind of test. The examples are from this repo (CONDITIONALS_BOUNDARY, NEGATE_CONDITIONALS, MATH, INLINE_CONSTS, PRIMITIVE_RETURNS, TRUE_RETURNS, FALSE_RETURNS, NULL_RETURNS, …)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Each mutator asks for a certain kind of test. The examples are from this repo -->
| Mutator                 | What it changes                          | What kills it                                                    |
|-------------------------|------------------------------------------|------------------------------------------------------------------|
| `CONDITIONALS_BOUNDARY` | `> 0` becomes `>= 0`                     | A test exactly on the boundary: `isPositive(0)` is false         |
| `NEGATE_CONDITIONALS`   | `==` becomes `!=`                        | A true case and a false case for every condition                 |
| `MATH`                  | `a + b` becomes `a - b`                  | Checking the exact result                                        |
| `INLINE_CONSTS`         | `n < 2` becomes `n < 3`                  | A value next to the constant: `isPrime(2)` is true               |
| `PRIMITIVE_RETURNS`     | `return x` becomes `return 0`            | An expected result that is not 0                                 |
| `TRUE_RETURNS`          | `return qtyOnHand == 0` becomes `return true` | `new StockService(1).isEmpty()` is false                    |
| `FALSE_RETURNS`         | `return true` becomes `return false`     | `isPrime(2)` is true                                             |
| `NULL_RETURNS`          | `build()` returns `null`                 | Using the built object afterwards                                |
| `VOID_METHOD_CALLS`     | The call to `validateNonNegative` is removed | `assertThrows` for a negative quantity                       |

</details>

`MATH` hides a small trap: `2 * 2` and `2 + 2` are both 4, and anything times or divided by 1 is
unchanged. Pick test values for which the wrong operator gives a different answer.

PIT groups its mutators. This project switches on `ALL`, to show as many kinds as possible. For real work
the default group is a better start, because it makes fewer mutants to look through:

<img src="images/tables/README/which-tests-kill-which-mutants.webp" width="700" alt="Table: Which tests kill which mutants? (DEFAULTS, STRONGER, ALL)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: Which tests kill which mutants? -->
| Group      | Mutants in this project | Killed    |
|------------|------------------------:|----------:|
| `DEFAULTS` |                     139 | 131 (94%) |
| `STRONGER` |                     179 | 170 (95%) |
| `ALL`      |                     324 | 308 (95%) |

</details>

`ALL` includes `INCREMENTS` (`i++` becomes `i--`), but you will not see it in this report. The only
increment in the code is the loop counter of `isPrime`, and PIT leaves the counters of `for` loops alone
because changing them tends to cause endless loops.

<a id="5-the-16-mutants-that-stay-alive"></a>
## <span style="color:hsl(100,80%,58%)">5. 🧟 <a name="h-05-the-16-mutants-that-stay-alive"><img src="images/icons/heading/README/05-the-16-mutants-that-stay-alive.svg" height="36" align="middle" alt="The 16 mutants that stay alive"></a></span>

**Nine are equivalent mutants.** The changed code behaves exactly like the original, so there is no
input that could make a test fail:

<img src="images/tables/README/the-16-mutants-that-stay-alive.webp" width="700" alt="Table: The 16 mutants that stay alive (max, min (2), clamp (2), FlatDiscount.apply (1), factorial (2), BankAccount.Builder (2))">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: The 16 mutants that stay alive -->
| Where                      | Mutant                                                   | Why nothing changes                                      |
|----------------------------|----------------------------------------------------------|----------------------------------------------------------|
| `max`, `min` (2)           | `a >= b` becomes `a > b`, `a <= b` becomes `a < b`       | For equal numbers it does not matter which one you return |
| `clamp` (2)                | `<` becomes `<=`, `>` becomes `>=`                       | On the limit, the value and the limit are the same (if `min <= max`) |
| `FlatDiscount.apply` (1)   | `discounted < 0` becomes `<= 0`                          | For exactly 0 both versions return 0                     |
| `factorial` (2)            | The `n == 1` check is switched off                       | The method goes one step further: 1 × 0! is still 1      |
| `BankAccount.Builder` (2)  | The `= 0.0` start value is removed                       | A `double` field starts at 0.0 anyway                    |

</details>

One of them needs a condition. The first `clamp` mutant is equivalent only while `min` is not larger than
`max`. For the impossible range in `clamp(5, 5, 3)` the original returns 3 and the mutant 5. The code never
says what should happen there, so there is no correct answer a test could check.

The last two rows show a useful side effect. An equivalent mutant sometimes points at code that does
nothing, which you could delete.

**Seven are never reached by a test** (`NO_COVERAGE`):

- Six are in `AbstractService.validatePositive`, which nothing calls. It is left unused on purpose,
  so that the report has an example of dead code.
- One is in `DiscountStrategyFactory`. The compiler adds a branch to the `switch` over an enum for values that did
  not exist when the code was compiled. No test can get there.

So 100% is not the target. The target is to be able to explain every mutant that is left.

<a id="6-how-do-you-run-it"></a>
## <span style="color:hsl(237,80%,58%)">6. 🚀 <a name="h-06-how-do-you-run-it"><img src="images/icons/heading/README/06-how-do-you-run-it.svg" height="36" align="middle" alt="How do you run it?"></a></span>

You need JDK 27 and Maven 3.9 or newer. The parent POMs are not on Maven Central, so install
[learning-bom](https://github.com/himnay/learning-bom) and [super-pom](https://github.com/himnay/super-pom)
first: run `mvn -N install` in a checkout of each, in that order.
[`ci.yml`](.github/workflows/ci.yml) does the same.

<img src="images/tables/README/how-do-you-run-it.webp" width="700" alt="Table: How do you run it? (Tests, then PIT, Tests only, PIT only, Tests and PIT with fewer mutators)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: How do you run it? -->
| Goal                               | Command                                                        |
|------------------------------------|----------------------------------------------------------------|
| Tests, then PIT                    | `mvn test`                                                     |
| Tests only                         | `mvn test -DskipPitest`                                        |
| PIT only                           | `mvn test-compile org.pitest:pitest-maven:mutationCoverage`    |
| Tests and PIT with fewer mutators  | `mvn test -Dmutators=DEFAULTS`                                 |

</details>

A full run takes about 20 seconds. The report is always written to `target/pit-reports/index.html`, and
each run replaces the one before it.

<a id="7-what-is-in-the-project"></a>
## <span style="color:hsl(15,80%,58%)">7. 🏗️ <a name="h-07-what-is-in-the-project"><img src="images/icons/heading/README/07-what-is-in-the-project.svg" height="36" align="middle" alt="What is in the project?"></a></span>

```text
src/
├── main/java/com/org/service/
│   ├── CalculatorService.java            arithmetic, isPositive, clamp, factorial, isPrime
│   ├── StockService.java                 stock counter: add, deduct, hasEnough
│   ├── BankAccount.java                  deposit, withdraw, transfer, interest (Builder)
│   ├── DiscountService.java              applies the chosen discount (Strategy context)
│   ├── AbstractService.java              input checks shared by StockService and DiscountService
│   └── discount/
│       ├── DiscountStrategy.java         the interface (Strategy)
│       ├── PercentageDiscount.java       a percentage off
│       ├── FlatDiscount.java             a fixed amount off, never below 0
│       ├── NoDiscount.java               leaves the price as it is (Null Object)
│       └── DiscountStrategyFactory.java  picks the strategy for a type
└── test/java/com/org/service/            one test class per service
```

The classes use a few well-known design patterns, so the tests have something more realistic to work on than
arithmetic:

<img src="images/tables/README/what-is-in-the-project.webp" width="700" alt="Table: What is in the project? (Strategy, Static factory, Null Object, Builder)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: What is in the project? -->
| Pattern        | Where                                | Why                                                                 |
|----------------|--------------------------------------|---------------------------------------------------------------------|
| Strategy       | `DiscountStrategy` and its three implementations | `DiscountService` can change the discount at run time   |
| Static factory | `DiscountStrategyFactory.create`     | One place decides which class belongs to a type                     |
| Null Object    | `NoDiscount`                         | "No discount" is an ordinary strategy, so no null checks            |
| Builder        | `BankAccount.Builder`                | Optional fields are named, and `build()` insists on an account id   |

</details>

The tests use these JUnit features:

<img src="images/tables/README/the-tests-use-these-junit-features.webp" width="700" alt="Table: The tests use these JUnit features (@Nested, @DisplayName, @ParameterizedTest with @CsvSource, @ParameterizedTest with @ValueSource, @BeforeEach, assertThrows, assertAll)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: The tests use these JUnit features -->
| Feature                                                                              | Used for                                                  |
|--------------------------------------------------------------------------------------|-----------------------------------------------------------|
| [`@Nested`][Nested], [`@DisplayName`][DisplayName]                                   | Grouping tests by behaviour and describing them in words  |
| [`@ParameterizedTest`][ParameterizedTest] with [`@CsvSource`][CsvSource]             | Many input and result rows for one test, good for boundaries |
| [`@ParameterizedTest`][ParameterizedTest] with [`@ValueSource`][ValueSource]         | One test for several single inputs                        |
| [`@BeforeEach`][BeforeEach]                                                          | A fresh object for every test                             |
| `assertThrows`, `assertAll`                                                          | Rejected input; several checks reported together          |

</details>

<a id="8-how-is-the-build-set-up"></a>
## <span style="color:hsl(152,80%,58%)">8. 🔨 <a name="h-08-how-is-the-build-set-up"><img src="images/icons/heading/README/08-how-is-the-build-set-up.svg" height="36" align="middle" alt="How is the build set up?"></a></span>

The project inherits its Java version and plugin settings through two parents:

```text
org.springframework.boot:spring-boot-starter-parent:4.1.2
  └── com.org.llm:super-pom:1.2.2            (imports learning-bom for library versions)
        └── com.org.test:mutation-testing:1.0-SNAPSHOT
```

<img src="images/tables/README/how-is-the-build-set-up.webp" width="700" alt="Table: How is the build set up? (Java, JUnit (Jupiter), pitest-maven, pitest-junit5-plugin)">

<details><summary>Table as text (to search, copy and use the links)</summary>

<!-- title: How is the build set up? -->
| Component            | Version (as of 2026) | Comes from                                |
|----------------------|----------------------|-------------------------------------------|
| Java                 | 27                   | super-pom, which also refuses an older JDK |
| JUnit (Jupiter)      | 6.0.3                | Spring Boot 4.1.2                         |
| pitest-maven         | 1.30.2               | super-pom `pitest-maven.version`          |
| pitest-junit5-plugin | 1.2.3                | super-pom `pitest-junit5-plugin.version`  |

</details>

Three things in [`pom.xml`](pom.xml) are worth knowing:

- **PIT runs in the `test` phase of every build.** The super-pom offers PIT too, but only in its optional
  `mutation-test` profile. This project is about PIT, so it declares the plugin itself.
- **PIT needs `pitest-junit5-plugin`** to find JUnit Jupiter tests. The name says 5, but it works with
  JUnit 6.
- **The Spring Boot and git-commit-id plugins are skipped.** They come with the super-pom, and
  there is no application here to package.

PIT reads and changes bytecode, so it has to know the class file format of your Java version. If it does
not, it stops with an error such as `Unsupported class file major version 69`. That is what PIT 1.19.1
did with Java 25 classes. The cure is a newer PIT.

**If you also want JaCoCo coverage**, declare `jacoco-maven-plugin` in the POM (the super-pom manages the version, 0.8.16) and
give surefire this `argLine`:

```xml
<argLine>@{argLine} --add-opens java.base/java.lang=ALL-UNNAMED</argLine>
```

JaCoCo passes its agent to the tests through the `argLine` property, and `@{argLine}` puts it in. The
super-pom sets an `argLine` without that placeholder, so the agent would never start and there would be
no coverage report.

<a id="9-references"></a>
## <span style="color:hsl(290,80%,58%)">9. 📚 <a name="h-09-references"><img src="images/icons/heading/README/09-references.svg" height="36" align="middle" alt="References"></a></span>

- [PIT](https://pitest.org), and its [list of mutators](https://pitest.org/quickstart/mutators/)
- [pitest-junit5-plugin](https://github.com/pitest/pitest-junit5-plugin)
- [JUnit User Guide (6.0.3)](https://docs.junit.org/6.0.3/overview.html)

<!-- JUnit classes mentioned above, linked to their source at the version this project builds with. -->

[BeforeEach]: https://github.com/junit-team/junit-framework/blob/r6.0.3/junit-jupiter-api/src/main/java/org/junit/jupiter/api/BeforeEach.java
[CsvSource]: https://github.com/junit-team/junit-framework/blob/r6.0.3/junit-jupiter-params/src/main/java/org/junit/jupiter/params/provider/CsvSource.java
[DisplayName]: https://github.com/junit-team/junit-framework/blob/r6.0.3/junit-jupiter-api/src/main/java/org/junit/jupiter/api/DisplayName.java
[Nested]: https://github.com/junit-team/junit-framework/blob/r6.0.3/junit-jupiter-api/src/main/java/org/junit/jupiter/api/Nested.java
[ParameterizedTest]: https://github.com/junit-team/junit-framework/blob/r6.0.3/junit-jupiter-params/src/main/java/org/junit/jupiter/params/ParameterizedTest.java
[ValueSource]: https://github.com/junit-team/junit-framework/blob/r6.0.3/junit-jupiter-params/src/main/java/org/junit/jupiter/params/provider/ValueSource.java
