# Running on Java 21 or 17

The backend targets Java 25. Spring Boot 4.2 itself supports Java 17 and later, so only our own code stands in the way.

| Target | Compiles as is? | What to change |
|---|---|---|
| 25 | Yes | |
| 21 | No | Unnamed variables (`_`): 7 places in 5 files |
| 17 | No | The same, plus 3 newer library calls |

In both cases, also change `java.version` in `backend/pom.xml` and the two `eclipse-temurin:25` images in `backend/Dockerfile`.

## Java 21

Unnamed variables became final in Java 22. The compiler reports the first one in each file:

```
cost-service/.../activity/ActivityLog.java:[39,43]    unnamed variables are not supported in -source 21
cost-service/.../car/CarController.java:[130,40]      unnamed variables are not supported in -source 21
cost-service/.../security/JwtCookieFilter.java:[38,35] unnamed variables are not supported in -source 21
cost-service/.../security/SecurityConfig.java:[43,52] unnamed variables are not supported in -source 21
insights-service/.../SecurityConfig.java:[56,69]      unnamed variables are not supported in -source 21
```

Fix: give them names, e.g. `catch (JwtException ignored)` and `(request, response, ex) -> ...`.

## Java 17

After that fix, three calls remain that were added in Java 21:

| Error | File | Replacement |
|---|---|---|
| `cannot find symbol: method ofVirtual()` | `ActivityLog.java` | A normal thread, or better a small thread pool |
| `cannot find symbol: method getLast()` | `ApiExceptionHandler.java` | `list.get(list.size() - 1)` |
| `cannot find symbol: method clamp(int,int,int)` | `InsightsController.java` | `Math.max(1, Math.min(limit, MAX_ENTRIES))` |

## Differences the compiler does not report

- `spring.threads.virtual.enabled` needs Java 21. On 17 Spring ignores it and uses its normal thread pool.
- On Java 21 to 23, a virtual thread that blocks inside `synchronized` also holds its carrier thread (fixed in 24 by
  JEP 491). Under heavy load that can limit throughput. It does not matter at this app's size.
- `///` comments are Markdown Javadoc from Java 23. Older versions treat them as plain comments, so nothing breaks.

## How this was checked

On 2026-12-27, on a copy of `backend/`:

1. Compiled with `./mvnw test-compile -Djava.version=21` and `=17`, which sets the compiler's `--release` flag. The errors above are its output.
2. Applied the fixes above and compiled again: both succeed.
3. Ran `./mvnw verify` on the patched copy with real JDK 17 and JDK 21, not only the `--release` flag. All 32 tests pass on both.
