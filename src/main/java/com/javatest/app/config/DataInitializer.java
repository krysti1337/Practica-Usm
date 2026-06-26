package com.javatest.app.config;

import com.javatest.app.entities.*;
import com.javatest.app.repositories.QuestionRepository;
import com.javatest.app.repositories.RoleRepository;
import com.javatest.app.repositories.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds: roles, default admin (admin@local / admin123), ~100 starter questions.
 * Idempotent — only inserts when the tables are empty.
 *
 * <p>All question text, options and explanations are authored in <b>Markdown</b>:
 * <ul>
 *   <li>{@code `inline code`} for class names / keywords / literals</li>
 *   <li>{@code **bold**} for concept names in explanations</li>
 *   <li>{@code <mark>…</mark>} to highlight the pivotal phrase</li>
 *   <li>{@code codeSnippet} (where present) renders as a syntax-highlighted ```java fence</li>
 * </ul>
 * Note: emphasis is never applied to <i>only</i> the correct option — that would leak the
 * answer. Inline code in options is content-driven (a token that is literally code) and is
 * applied uniformly across all four choices.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DataInitializer.class);

    private final RoleRepository roles;
    private final UserRepository users;
    private final QuestionRepository questions;
    private final PasswordEncoder encoder;

    /**
     * Bootstrap admin credentials come from config, NOT source. Set in application-dev.properties
     * for local convenience; in prod supply via env/secret. If either is blank, no admin is seeded
     * (so prod never ships a known default account).
     */
    @org.springframework.beans.factory.annotation.Value("${app.admin.email:}")
    private String adminEmail;

    @org.springframework.beans.factory.annotation.Value("${app.admin.password:}")
    private String adminPassword;

    public DataInitializer(RoleRepository roles, UserRepository users,
                           QuestionRepository questions, PasswordEncoder encoder) {
        this.roles = roles;
        this.users = users;
        this.questions = questions;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedRoles();
        seedAdmin();
        seedQuestions();
    }

    private void seedRoles() {
        if (roles.findByName(Role.USER).isEmpty())  roles.save(new Role(Role.USER));
        if (roles.findByName(Role.ADMIN).isEmpty()) roles.save(new Role(Role.ADMIN));
    }

    private void seedAdmin() {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.info("No app.admin.email/password configured — skipping admin bootstrap.");
            return;
        }
        if (users.existsByEmailIgnoreCase(adminEmail)) return;
        User admin = new User(adminEmail.toLowerCase(), encoder.encode(adminPassword), "Admin");
        admin.addRole(roles.findByName(Role.USER).orElseThrow());
        admin.addRole(roles.findByName(Role.ADMIN).orElseThrow());
        users.save(admin);
        log.info("Seeded bootstrap admin account: {}", adminEmail);
    }

    private void seedQuestions() {
        if (questions.count() > 0) return;

        // ─────────────────────────────────────────────────────────────
        // JAVA CORE  (34 questions)
        // ─────────────────────────────────────────────────────────────
        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "Which collection does **not** allow duplicate elements?", null,
                "A `Set` is <mark>unique by contract</mark>; `List`, `Queue` and `Deque` all accept duplicates.",
                opt("`List`", false), opt("`Set`", true), opt("`Queue`", false), opt("`Deque`", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "What is the default initial capacity of a `HashMap`?", null,
                "Default capacity is <mark>`16`</mark> with a load factor of `0.75` since Java 8.",
                opt("`8`", false), opt("`16`", true), opt("`32`", false), opt("`64`", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "What is the default **load factor** of a `HashMap`?", null,
                "`0.75` — it balances <mark>space against collision rate</mark>. The map resizes once `size > capacity * loadFactor`.",
                opt("`0.5`", false), opt("`0.75`", true), opt("`0.85`", false), opt("`1.0`", false));

        save(QuestionType.CODE_OUTPUT, Category.JAVA_CORE,
                "What does this print? Watch `==` vs `.equals()`.",
                """
                String a = "hello";
                String b = new String("hello");
                System.out.println(a == b);
                System.out.println(a.equals(b));""",
                "`==` compares **references** — `b` is a <mark>new object</mark> on the heap, so `false`. "
                + "`.equals()` compares **contents**, so `true`.",
                opt("`true` `true`", false), opt("`false` `true`", true),
                opt("`true` `false`", false), opt("`false` `false`", false));

        save(QuestionType.CODE_OUTPUT, Category.JAVA_CORE,
                "What is printed?",
                """
                List<Integer> list = List.of(1, 2, 3);
                list.add(4);
                System.out.println(list);""",
                "`List.of(...)` returns an <mark>immutable</mark> list — `add()` throws `UnsupportedOperationException`.",
                opt("`[1, 2, 3, 4]`", false), opt("`[1, 2, 3]`", false),
                opt("`UnsupportedOperationException`", true), opt("`NullPointerException`", false));

        save(QuestionType.CODE_OUTPUT, Category.JAVA_CORE,
                "What does this print? Watch the <mark>boundary at 127</mark>.",
                """
                Integer a = 127, b = 127;
                Integer c = 128, d = 128;
                System.out.println(a == b);
                System.out.println(c == d);""",
                "The **Integer cache** holds `-128..127`. `a` and `b` share the cached instance → `true`; "
                + "`c` and `d` are above the cache so they are <mark>distinct objects</mark> → `false`.",
                opt("`true` `true`", false), opt("`true` `false`", true),
                opt("`false` `true`", false), opt("`false` `false`", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "Why is the `String` class `final`?", null,
                "<mark>Immutability and security</mark>: a subclass could otherwise break interning, hashing and "
                + "the security checks that trust `String` values (class loaders, file paths).",
                opt("So it can be stack-allocated", false),
                opt("To preserve immutability and security guarantees", true),
                opt("Because it implements `Serializable`", false),
                opt("To force composition over inheritance", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "Which collection gives `O(1)` random access by index?", null,
                "`ArrayList` is <mark>array-backed</mark> → `O(1)` `get(i)`. `LinkedList` walks nodes → `O(n)`.",
                opt("`LinkedList`", false), opt("`ArrayList`", true),
                opt("`ArrayDeque`", false), opt("`PriorityQueue`", false));

        save(QuestionType.CODE_OUTPUT, Category.JAVA_CORE,
                "What is printed?",
                """
                StringBuilder sb = new StringBuilder("ab");
                String s = sb.append("c").toString();
                System.out.println(s + sb.length());""",
                "`append` <mark>mutates `sb` in place</mark>; it is now `abc` with length `3`, so the output is `abc3`.",
                opt("`abc2`", false), opt("`abc3`", true),
                opt("`ab3`", false), opt("`abc4`", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "Which one **can** hold instance state (fields)?", null,
                "**Abstract classes** can hold <mark>instance fields</mark>; **interfaces** only allow "
                + "`public static final` constants.",
                opt("Interface", false), opt("Abstract class", true),
                opt("Neither", false), opt("Both", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "`try`-with-resources requires the resource to implement…", null,
                "<mark>`AutoCloseable`</mark> — its `close()` is called automatically at the end of the block.",
                opt("`Closeable` only", false), opt("`AutoCloseable`", true),
                opt("`Disposable`", false), opt("`Resource`", false));

        save(QuestionType.CODE_OUTPUT, Category.JAVA_CORE,
                "What does this method return?",
                """
                public int test() {
                    try { return 1; }
                    finally { return 2; }
                }""",
                "`finally` runs after `try`, and its `return` <mark>overrides</mark> the one from `try` → `2`. "
                + "(Returning from `finally` is a code smell.)",
                opt("`1`", false), opt("`2`", true), opt("`0`", false), opt("Compilation error", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "Which must be declared in the signature or caught?", null,
                "<mark>Checked exceptions</mark> are part of the method contract. `RuntimeException` and `Error` are unchecked.",
                opt("`RuntimeException`", false), opt("`Error`", false),
                opt("Checked exceptions", true), opt("All `Throwable`s", false));

        save(QuestionType.CODE_OUTPUT, Category.JAVA_CORE,
                "What is printed?",
                """
                int sum = Stream.of(1, 2, 3, 4)
                                .filter(n -> n % 2 == 0)
                                .mapToInt(Integer::intValue)
                                .sum();
                System.out.println(sum);""",
                "The even values are `2` and `4`, so the sum is <mark>`6`</mark>.",
                opt("`10`", false), opt("`6`", true), opt("`4`", false), opt("`2`", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "How many times can a `Stream` be consumed?", null,
                "Exactly <mark>once</mark> — after a terminal operation the stream is closed and reusing it throws "
                + "`IllegalStateException`.",
                opt("Once", true), opt("Twice", false),
                opt("Unlimited", false), opt("Equal to the element count", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "Stream intermediate operations like `map`/`filter` are…", null,
                "<mark>Lazy</mark> — nothing runs until a terminal op (`collect`, `forEach`, `count`, …) triggers the pipeline.",
                opt("Eager — executed immediately", false),
                opt("Lazy — executed when a terminal op runs", true),
                opt("Asynchronous by default", false),
                opt("Parallel by default", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "What does the `volatile` keyword guarantee?", null,
                "<mark>Visibility</mark> of writes across threads — but **not** atomicity. `i++` on a `volatile` is "
                + "still a non-atomic read-modify-write.",
                opt("Atomicity and visibility", false),
                opt("Only atomicity", false),
                opt("Only visibility — not atomicity", true),
                opt("Thread-local storage", false));

        save(QuestionType.CODE_OUTPUT, Category.JAVA_CORE,
                "Two threads run this concurrently. What may the final value be?",
                """
                static int counter = 0;
                void increment() { counter++; }
                // each of 2 threads calls increment() 1000 times""",
                "`counter++` is a non-atomic **read-modify-write**. Lost updates make <mark>any value from 1000 to 2000</mark> possible.",
                opt("Always `2000`", false),
                opt("Always `1000`", false),
                opt("Any value between `1000` and `2000`", true),
                opt("Compilation error", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "A non-static `synchronized` method locks on…", null,
                "The <mark>receiver object (`this`)</mark>. A `static synchronized` method locks on the `Class` object instead.",
                opt("The `Class` object", false),
                opt("The receiver (`this`)", true),
                opt("A new monitor per call", false),
                opt("The current thread", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "`ExecutorService.submit()` returns…", null,
                "A <mark>`Future<T>`</mark> — call `get()` to block for the result or `cancel()` to abort.",
                opt("`void`", false), opt("`Future<T>`", true),
                opt("`Runnable`", false), opt("`Thread`", false));

        save(QuestionType.CODE_OUTPUT, Category.JAVA_CORE,
                "What is printed?",
                """
                List<String> a = new ArrayList<String>();
                List<Integer> b = new ArrayList<Integer>();
                System.out.println(a.getClass() == b.getClass());""",
                "<mark>Type erasure</mark>: at runtime both are just `ArrayList` — the generic type is erased, so `true`.",
                opt("`false`", false), opt("`true`", true),
                opt("Compilation error", false), opt("`ClassCastException`", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "What is `? extends Number` in `List<? extends Number>`?", null,
                "An **upper-bounded wildcard** — you can <mark>read</mark> elements as `Number` but cannot safely "
                + "`add` anything except `null` (PECS: *producer-extends, consumer-super*).",
                opt("Lower bound — a superclass of `Number`", false),
                opt("Upper bound — a subclass of `Number`", true),
                opt("Exact match — only `Number`", false),
                opt("Any type — same as `List<?>`", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "A `record` automatically generates…", null,
                "<mark>`equals`, `hashCode`, `toString`</mark> plus a canonical constructor and accessor methods.",
                opt("Only a canonical constructor", false),
                opt("Only accessor methods", false),
                opt("`equals`, `hashCode`, `toString`, constructor and accessors", true),
                opt("Nothing — records are syntax sugar only", false));

        save(QuestionType.CODE_OUTPUT, Category.JAVA_CORE,
                "What does this print?",
                """
                Object o = "hello";
                int len = switch (o) {
                    case String s -> s.length();
                    case Integer i -> i;
                    default -> -1;
                };
                System.out.println(len);""",
                "**Pattern matching for `switch`** matches `String`, binds `s`, and returns `s.length()` = <mark>`5`</mark>.",
                opt("`-1`", false), opt("`5`", true),
                opt("`0`", false), opt("Compilation error", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "A `sealed` class is used to…", null,
                "Restrict the <mark>permitted subtypes</mark> (via `permits`), enabling exhaustive `switch` with no `default`.",
                opt("Prevent instantiation", false),
                opt("Limit the set of allowed direct subtypes", true),
                opt("Hide all members from reflection", false),
                opt("Make every field `final`", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "A functional interface has exactly how many abstract methods?", null,
                "Exactly <mark>one</mark>. `default` and `static` methods don't count toward the total.",
                opt("Zero", false), opt("Exactly one", true),
                opt("At most two", false), opt("Any number", false));

        save(QuestionType.CODE_OUTPUT, Category.JAVA_CORE,
                "What does this print?",
                """
                Function<Integer, Integer> f = x -> x + 1;
                Function<Integer, Integer> g = f.andThen(x -> x * 2);
                System.out.println(g.apply(3));""",
                "`andThen` runs `f` first: `f(3) = 4`, then `4 * 2` = <mark>`8`</mark>. (`compose` would run the other one first.)",
                opt("`6`", false), opt("`7`", false), opt("`8`", true), opt("`9`", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "How does `HashMap` handle hash collisions since Java 8?", null,
                "A linked list per bucket, <mark>promoted to a red-black tree</mark> once a bucket grows past 8 entries.",
                opt("Open addressing (linear probing)", false),
                opt("Linked list, promoted to a red-black tree at threshold 8", true),
                opt("Throws on collision", false),
                opt("Rehashes the entire map", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "How does `ConcurrentHashMap` achieve thread-safety?", null,
                "Java 8+ uses <mark>per-bucket CAS</mark> plus `synchronized` blocks on tree nodes — far finer-grained "
                + "than `Collections.synchronizedMap`.",
                opt("Synchronizes every method on the whole map", false),
                opt("Per-bucket CAS / `synchronized` blocks (no global lock)", true),
                opt("One `ReentrantLock` for the whole map", false),
                opt("Copy-on-write semantics", false));

        save(QuestionType.CODE_OUTPUT, Category.JAVA_CORE,
                "What does this print?",
                """
                String s = null;
                Optional<String> o = Optional.ofNullable(s);
                System.out.println(o.orElse("default"));""",
                "`ofNullable` accepts `null` and wraps it as <mark>empty</mark>; `orElse` then returns the fallback `default`.",
                opt("`null`", false), opt("`default`", true),
                opt("`NullPointerException`", false), opt("*(empty string)*", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "`Optional.of(null)` does what?", null,
                "Throws <mark>`NullPointerException`</mark>. Use `Optional.ofNullable` to safely wrap a possibly-null value.",
                opt("Returns `Optional.empty()`", false),
                opt("Throws `NullPointerException`", true),
                opt("Throws `IllegalStateException`", false),
                opt("Returns `null`", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "Which method does **not** exist on `Object`?", null,
                "`compareTo` belongs to <mark>`Comparable`</mark>, not `Object`. The rest (`hashCode`, `getClass`, "
                + "`toString`, …) are all declared on `Object`.",
                opt("`hashCode()`", false), opt("`getClass()`", false),
                opt("`compareTo()`", true), opt("`toString()`", false));

        save(QuestionType.CODE_OUTPUT, Category.JAVA_CORE,
                "What does this print?",
                """
                enum Color { RED, GREEN, BLUE }
                System.out.println(Color.RED.ordinal() + ":" + Color.BLUE.ordinal());""",
                "`ordinal()` is the <mark>zero-based</mark> declaration index: `RED = 0`, `BLUE = 2` → `0:2`.",
                opt("`1:3`", false), opt("`0:2`", true),
                opt("`0:3`", false), opt("`1:2`", false));

        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "Best class for a thread-safe counter under **heavy** contention?", null,
                "<mark>`LongAdder`</mark> stripes the count across cells to cut CAS contention — it outperforms "
                + "`AtomicLong` under heavy writes (at the cost of approximate reads mid-update).",
                opt("`AtomicLong`", false), opt("`LongAdder`", true),
                opt("`volatile long`", false), opt("`synchronized` long counter", false));

        // ─────────────────────────────────────────────────────────────
        // SPRING  (33 questions)
        // ─────────────────────────────────────────────────────────────
        save(QuestionType.THEORETICAL, Category.SPRING,
                "What is the default scope of a Spring bean?", null,
                "<mark>`singleton`</mark> — one shared instance per Spring container.",
                opt("`prototype`", false), opt("`singleton`", true),
                opt("`request`", false), opt("`session`", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "Which form of dependency injection does Spring **recommend**?", null,
                "<mark>Constructor injection</mark> — dependencies are explicit, the bean can be `final`/immutable, "
                + "and tests can pass mocks with no reflection.",
                opt("Field injection with `@Autowired`", false),
                opt("Setter injection", false),
                opt("Constructor injection", true),
                opt("`ApplicationContext.getBean` lookups", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "By default `@Transactional` rolls back on…", null,
                "<mark>Unchecked exceptions</mark> (`RuntimeException`) and `Error`. Checked exceptions **commit** "
                + "unless you set `rollbackFor`.",
                opt("All exceptions", false),
                opt("Checked exceptions only", false),
                opt("`RuntimeException` and `Error`", true),
                opt("Never — rollback must be manual", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "`@SpringBootApplication` is shorthand for which three annotations?", null,
                "<mark>`@Configuration` + `@EnableAutoConfiguration` + `@ComponentScan`</mark>.",
                opt("`@Configuration` + `@ComponentScan` + `@ConfigurationProperties`", false),
                opt("`@Configuration` + `@EnableAutoConfiguration` + `@ComponentScan`", true),
                opt("`@Service` + `@Configuration` + `@EnableJpaRepositories`", false),
                opt("`@EnableAutoConfiguration` + `@ComponentScan` + `@RestController`", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "`@RestController` differs from `@Controller` because it…", null,
                "Combines `@Controller` with <mark>`@ResponseBody`</mark> — handler return values are serialised "
                + "directly (no view resolver).",
                opt("Adds `@ResponseBody` to every handler method", true),
                opt("Adds `@RequestMapping` at class level", false),
                opt("Disables Spring Security", false),
                opt("Forces JSON serialisation only", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "What is the primary purpose of `@Repository`?", null,
                "A component stereotype that also enables <mark>persistence-exception translation</mark> into "
                + "Spring's `DataAccessException` hierarchy.",
                opt("Marks the class as a JPA entity", false),
                opt("Enables transaction management", false),
                opt("Component + persistence-exception translation", true),
                opt("Generates SQL automatically", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "`@Value` vs `@ConfigurationProperties` — which is which?", null,
                "`@Value` injects a <mark>single</mark> property; `@ConfigurationProperties` binds a whole "
                + "<mark>typed group</mark> of properties to a bean.",
                opt("`@Value` = single property; `@ConfigurationProperties` = typed group", true),
                opt("`@Value` = groups; `@ConfigurationProperties` = single value", false),
                opt("They are aliases", false),
                opt("Neither — only `@Bean` is used", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "When is `@PostConstruct` invoked?", null,
                "<mark>After dependency injection completes</mark>, before the bean is put into service.",
                opt("Before the constructor runs", false),
                opt("After DI completes, before first use", true),
                opt("Only when the bean is destroyed", false),
                opt("During context shutdown", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "Which annotation extracts the `id` from `/users/{id}`?", null,
                "<mark>`@PathVariable`</mark> binds URI template variables; `@RequestParam` reads the query string.",
                opt("`@RequestParam`", false), opt("`@PathVariable`", true),
                opt("`@RequestBody`", false), opt("`@RequestHeader`", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "`@RequestParam` pulls values from…", null,
                "The <mark>query string or form-encoded body</mark>. URI path templates use `@PathVariable`.",
                opt("URI path templates", false),
                opt("Query string or form body", true),
                opt("The JSON request body", false),
                opt("HTTP headers", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "`ResponseEntity` is used to…", null,
                "Return a body together with a custom <mark>status code and headers</mark> in one value.",
                opt("Wrap exceptions thrown by controllers", false),
                opt("Return a body with status + headers", true),
                opt("Configure the embedded servlet container", false),
                opt("Inject the current `HttpServletResponse`", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "Spring Data: what does `findByEmailAndActiveTrue` do?", null,
                "Derives <mark>`WHERE email = ?1 AND active = true`</mark> by parsing the method name.",
                opt("Throws — method names aren't allowed", false),
                opt("Calls a stored procedure of that name", false),
                opt("Derives `WHERE email = ?1 AND active = true`", true),
                opt("Looks up a `@NamedQuery` only", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "Difference between JPQL and a native `@Query`?", null,
                "JPQL queries <mark>entities and their fields</mark> via the JPA metamodel; a native query is "
                + "<mark>raw SQL</mark> against table/column names.",
                opt("JPQL targets columns; native targets entities", false),
                opt("JPQL targets entities; native is raw SQL", true),
                opt("They are identical", false),
                opt("Native `@Query` supports only `SELECT`", false));

        save(QuestionType.CODE_OUTPUT, Category.SPRING,
                "Which rows does this return for `page 0, size 20`?",
                """
                Page<User> page = userRepo.findAll(PageRequest.of(0, 20));""",
                "`PageRequest.of(page, size)` is <mark>0-based</mark>, so page `0` is the first `20` rows.",
                opt("Rows 21..40", false), opt("Rows 1..20", false),
                opt("Rows 0..19 (first 20)", true), opt("All rows, ignoring paging", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "`Propagation.REQUIRES_NEW` vs `REQUIRED`?", null,
                "`REQUIRED` joins an existing transaction (or starts one). `REQUIRES_NEW` always <mark>suspends</mark> "
                + "the current transaction and starts a fresh one.",
                opt("Both join the existing transaction", false),
                opt("`REQUIRED` always creates new; `REQUIRES_NEW` joins", false),
                opt("`REQUIRED` joins; `REQUIRES_NEW` suspends and starts new", true),
                opt("They are equivalent", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "`@Async` needs which enabling annotation?", null,
                "<mark>`@EnableAsync`</mark> activates a `TaskExecutor` so `@Async` methods run on a separate thread.",
                opt("`@EnableScheduling`", false), opt("`@EnableAsync`", true),
                opt("`@EnableTransactionManagement`", false), opt("`@EnableAutoConfiguration`", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "Where does Spring Security store the authenticated principal?", null,
                "In `SecurityContextHolder`, backed by a <mark>`ThreadLocal`</mark> by default so each request "
                + "thread sees its own user.",
                opt("`HttpSession` only", false),
                opt("`SecurityContextHolder` (`ThreadLocal` by default)", true),
                opt("A static field on `UserService`", false),
                opt("The `ApplicationContext`", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "Why is `BCryptPasswordEncoder` preferred over plain `SHA-256`?", null,
                "It is <mark>slow by design and auto-salted</mark> — resisting brute-force and rainbow-table attacks.",
                opt("It produces shorter hashes", false),
                opt("Slow, salted, built for password storage", true),
                opt("It supports symmetric encryption", false),
                opt("It is FIPS-compliant by default", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "`UserDetailsService` defines which method?", null,
                "<mark>`loadUserByUsername(String)`</mark> returning `UserDetails` — called during authentication.",
                opt("`authenticate(Authentication)`", false),
                opt("`loadUserByUsername(String)`", true),
                opt("`findUser(String, String)`", false),
                opt("`getCurrentUser()`", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "An `@Around` advice must accept which parameter?", null,
                "<mark>`ProceedingJoinPoint`</mark> — call `proceed()` to invoke the target method and capture its result.",
                opt("`JoinPoint`", false),
                opt("`ProceedingJoinPoint`", true),
                opt("`MethodInvocation`", false),
                opt("`AspectContext`", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "`@Profile(\"prod\")` on a bean means it is…", null,
                "Loaded <mark>only when the `prod` profile is active</mark> (e.g. `spring.profiles.active=prod`).",
                opt("Loaded in every profile", false),
                opt("Loaded only when `prod` is active", true),
                opt("Excluded from `prod`", false),
                opt("Lazy-initialised by default", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "`@ConditionalOnProperty` does what?", null,
                "Registers the bean <mark>only when the named property exists or matches</mark> — used for opt-in features.",
                opt("Registers the bean only if a property matches", true),
                opt("Forces eager initialisation", false),
                opt("Disables autoconfiguration", false),
                opt("Adds the property to `application.properties`", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "When does `@Scheduled(cron = \"0 0 * * * *\")` fire?", null,
                "At the <mark>top of every hour</mark>. Spring cron is `sec min hour day month day-of-week`.",
                opt("Every minute", false),
                opt("Every hour, at minute 0 second 0", true),
                opt("Every second", false),
                opt("Once at startup", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "`@SpringBootTest` loads…", null,
                "The <mark>full application context</mark> (or a web-environment slice) for integration tests.",
                opt("Only the test classes", false),
                opt("A persistence-layer slice only", false),
                opt("The full Spring application context", true),
                opt("Nothing — it just enables `@ParameterizedTest`", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "`MockMvc` is used to…", null,
                "Drive Spring MVC controllers in tests <mark>without binding to a real server port</mark>.",
                opt("Mock JPA entities", false),
                opt("Test MVC controllers without a real port", true),
                opt("Generate OpenAPI docs", false),
                opt("Replace Spring Security in tests", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "`ApplicationContext` vs `BeanFactory` — key difference?", null,
                "`ApplicationContext` <mark>extends `BeanFactory`</mark> and adds eager singletons, events, "
                + "message sources and AOP weaving.",
                opt("`BeanFactory` is eager; `ApplicationContext` is lazy", false),
                opt("`ApplicationContext` extends `BeanFactory` + events, messages, AOP", true),
                opt("They are unrelated APIs", false),
                opt("`BeanFactory` supports DI; `ApplicationContext` doesn't", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "Which bean scope is created per HTTP request?", null,
                "<mark>`request`</mark> scope — one bean instance per incoming HTTP request.",
                opt("`singleton`", false), opt("`prototype`", false),
                opt("`request`", true), opt("`application`", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "Spring Boot auto-configuration is driven by…", null,
                "<mark>Classpath presence + conditional checks</mark> on properties and existing beans, declared via "
                + "`AutoConfiguration` imports.",
                opt("XML configuration only", false),
                opt("Classpath scan + conditional checks", true),
                opt("Java-agent bytecode instrumentation", false),
                opt("A registry at `start.spring.io`", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "What does component scanning look for by default?", null,
                "<mark>`@Component` and its stereotypes</mark> (`@Service`, `@Repository`, `@Controller`) within the "
                + "base package and below.",
                opt("All public classes", false),
                opt("`@Component` and its meta-annotations in the base package", true),
                opt("Only `@Bean` methods", false),
                opt("Classes named `*Service`/`*Repository`", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "`@Lazy` on a singleton bean means…", null,
                "It is instantiated on <mark>first use</mark>, not at context startup.",
                opt("Created at context startup", false),
                opt("Created on first use", true),
                opt("Recreated on every injection", false),
                opt("Serialized to disk between uses", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "Which exception triggers a default `@Transactional` rollback?", null,
                "`IllegalStateException` is <mark>unchecked</mark> → rollback. The checked ones commit unless "
                + "`rollbackFor` is set.",
                opt("`IOException`", false), opt("`SQLException`", false),
                opt("`IllegalStateException`", true), opt("`InterruptedException`", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "`@EventListener` lets a bean…", null,
                "Subscribe to <mark>`ApplicationEvent`s</mark> — both built-in (`ContextRefreshedEvent`) and custom "
                + "ones published via `ApplicationEventPublisher`.",
                opt("Listen to JPA entity-lifecycle callbacks", false),
                opt("Subscribe to Spring `ApplicationEvent`s", true),
                opt("Replace WebSocket handlers", false),
                opt("Schedule cron jobs", false));

        save(QuestionType.THEORETICAL, Category.SPRING,
                "Which component parses `multipart/form-data` in Spring MVC?", null,
                "The <mark>`MultipartResolver`</mark> — Spring Boot auto-configures `StandardServletMultipartResolver`.",
                opt("`CharacterEncodingFilter`", false),
                opt("`MultipartResolver` / `MultipartFilter`", true),
                opt("`CsrfFilter`", false),
                opt("`HiddenHttpMethodFilter`", false));

        // ─────────────────────────────────────────────────────────────
        // DATABASES  (34 questions)
        // ─────────────────────────────────────────────────────────────
        save(QuestionType.THEORETICAL, Category.DATABASES,
                "Which JPA fetch type is the default for `@OneToMany`?", null,
                "`@OneToMany` and `@ManyToMany` default to <mark>`LAZY`</mark>; `@ManyToOne` and `@OneToOne` default to `EAGER`.",
                opt("`EAGER`", false), opt("`LAZY`", true),
                opt("`AUTO`", false), opt("None — must be set", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "Which isolation level prevents non-repeatable reads but allows **phantom** reads?", null,
                "<mark>`REPEATABLE_READ`</mark> locks the rows it has read, but new rows can still match the same predicate.",
                opt("`READ_UNCOMMITTED`", false), opt("`READ_COMMITTED`", false),
                opt("`REPEATABLE_READ`", true), opt("`SERIALIZABLE`", false));

        save(QuestionType.CODE_OUTPUT, Category.DATABASES,
                "Given a `users` table of 5 rows where every `email` is non-null, what does this return?",
                """
                SELECT COUNT(*) FROM users WHERE email IS NULL;""",
                "No row matches the predicate, so `COUNT(*)` returns <mark>`0`</mark>.",
                opt("`5`", false), opt("`NULL`", false),
                opt("`0`", true), opt("Error", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "**ACID** stands for…", null,
                "<mark>Atomicity, Consistency, Isolation, Durability</mark> — the four guarantees of a transactional DBMS.",
                opt("Atomicity, Consistency, Isolation, Durability", true),
                opt("Auditing, Caching, Indexing, Durability", false),
                opt("Atomicity, Concurrency, Integrity, Determinism", false),
                opt("Asynchrony, Consistency, Idempotency, Durability", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "`INNER JOIN` returns…", null,
                "Only rows that satisfy the join predicate in <mark>both</mark> tables.",
                opt("All left + matching right", false),
                opt("All right + matching left", false),
                opt("Only rows matching in both tables", true),
                opt("The cross product of both", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "`LEFT JOIN` returns…", null,
                "<mark>All left-side rows</mark> plus matched right-side rows (`NULL` where unmatched).",
                opt("Only matched rows", false),
                opt("All left rows + matched right (`NULL` if unmatched)", true),
                opt("All right rows + matched left", false),
                opt("The cross product", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "Best index type for **range scans** (`>`, `<`, `BETWEEN`)?", null,
                "<mark>B-tree</mark> keeps keys sorted, supporting ranges. A hash index only does equality.",
                opt("Hash", false), opt("B-tree", true),
                opt("Bitmap", false), opt("GIN", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "A `PRIMARY KEY` implies which constraints?", null,
                "<mark>`NOT NULL` + `UNIQUE`</mark>, backed by an index (often clustered).",
                opt("Only `UNIQUE`", false),
                opt("Only `NOT NULL`", false),
                opt("`NOT NULL` + `UNIQUE` (and is indexed)", true),
                opt("`CHECK` + `UNIQUE`", false));

        save(QuestionType.CODE_OUTPUT, Category.DATABASES,
                "Is this query valid in standard SQL?",
                """
                SELECT department, name, COUNT(*)
                FROM employees
                GROUP BY department;""",
                "`name` is neither aggregated nor in `GROUP BY`, so standard SQL <mark>rejects it</mark>. "
                + "(MySQL with `ONLY_FULL_GROUP_BY` off would pick an arbitrary value.)",
                opt("Yes — `name` is implicitly aggregated", false),
                opt("No — `name` must be grouped or aggregated", true),
                opt("Yes — only on PostgreSQL", false),
                opt("Yes — `name` returns `NULL`", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "`HAVING` differs from `WHERE` because…", null,
                "`WHERE` filters rows <mark>before</mark> aggregation; `HAVING` filters groups <mark>after</mark>.",
                opt("`WHERE` works on aggregates, `HAVING` on rows", false),
                opt("`HAVING` filters groups after aggregation; `WHERE` filters rows before", true),
                opt("`HAVING` is a synonym for `WHERE`", false),
                opt("`WHERE` only works with `GROUP BY`", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "`UNION` vs `UNION ALL` — the difference?", null,
                "`UNION` <mark>removes duplicates</mark> (an extra sort/hash); `UNION ALL` keeps every row.",
                opt("`UNION` keeps duplicates; `UNION ALL` removes them", false),
                opt("`UNION` removes duplicates; `UNION ALL` keeps them", true),
                opt("They are identical", false),
                opt("`UNION ALL` is non-standard", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "**DDL** vs **DML** — which is which?", null,
                "DDL changes <mark>schema</mark> (`CREATE`/`ALTER`/`DROP`); DML changes <mark>data</mark> "
                + "(`INSERT`/`UPDATE`/`DELETE`).",
                opt("DDL = data, DML = schema", false),
                opt("DDL = schema; DML = data", true),
                opt("They are synonyms", false),
                opt("DDL = indexes; DML = tables", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "`TRUNCATE` vs `DELETE FROM table`?", null,
                "`TRUNCATE` is DDL-like: <mark>fast, skips row triggers, often not rollbackable</mark>. `DELETE` is "
                + "row-by-row, fires triggers and is transactional.",
                opt("`TRUNCATE` is row-by-row; `DELETE` is bulk", false),
                opt("`TRUNCATE` is faster, skips triggers, hard to roll back", true),
                opt("They are identical", false),
                opt("`TRUNCATE` only drops columns", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "What does **1NF** require?", null,
                "<mark>Atomic column values</mark> — no repeating groups or multi-valued attributes.",
                opt("No transitive dependencies", false),
                opt("Atomic (indivisible) column values", true),
                opt("Every column to be a key", false),
                opt("All foreign keys indexed", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "**3NF** removes…", null,
                "<mark>Transitive dependencies</mark> — non-key columns must depend only on the primary key.",
                opt("Multi-valued attributes", false),
                opt("Partial dependencies on a composite key", false),
                opt("Transitive dependencies (non-key → non-key)", true),
                opt("All `NULL` values", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "When does **denormalisation** make sense?", null,
                "When <mark>read performance</mark> outweighs the cost of redundancy and write-time consistency "
                + "(e.g. reporting/analytical tables).",
                opt("Always — it's always faster", false),
                opt("To trade redundancy for read speed in read-heavy workloads", true),
                opt("Only in NoSQL databases", false),
                opt("Never — it violates ACID", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "Why use `PreparedStatement` over `Statement`?", null,
                "Parameter binding <mark>prevents SQL injection</mark> and lets the server reuse a cached query plan.",
                opt("It returns more columns", false),
                opt("Prevents SQL injection + reuses cached plans", true),
                opt("It is required for transactions", false),
                opt("It supports stored procedures only", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "What is `HikariCP`?", null,
                "A lightweight, fast <mark>JDBC connection pool</mark> — the default in Spring Boot 2+.",
                opt("A JPA provider", false),
                opt("A JDBC connection pool", true),
                opt("A NoSQL database", false),
                opt("A SQL formatter", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "What are the JPA entity states?", null,
                "<mark>transient, managed, detached, removed</mark> — new, attached, was-attached, and scheduled-for-delete.",
                opt("new, used, closed, dead", false),
                opt("transient, managed, detached, removed", true),
                opt("clean, dirty, flushed, locked", false),
                opt("open, closed, frozen, archived", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "What is the **N+1 select** problem?", null,
                "1 query loads N parents, then a lazy association fires <mark>1 query per parent</mark> → N+1 round "
                + "trips. Fix with `JOIN FETCH`, `@EntityGraph` or batch fetching.",
                opt("N queries each returning 1 row", false),
                opt("1 parent query + N follow-up queries for children", true),
                opt("A Hibernate cache-eviction strategy", false),
                opt("A type of deadlock", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "Which cascade type propagates deletes from parent to child?", null,
                "<mark>`CascadeType.REMOVE`</mark> (or `CascadeType.ALL`, which includes it).",
                opt("`MERGE`", false), opt("`PERSIST`", false),
                opt("`REMOVE`", true), opt("`DETACH`", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "`orphanRemoval` vs `CascadeType.REMOVE` — the difference?", null,
                "`CascadeType.REMOVE` deletes children when the parent is removed. `orphanRemoval` <mark>also</mark> "
                + "deletes a child once it's removed from the parent's collection.",
                opt("They are aliases", false),
                opt("`orphanRemoval` also deletes children removed from the collection", true),
                opt("`orphanRemoval` only works on `@OneToOne`", false),
                opt("`CascadeType.REMOVE` is JPA; `orphanRemoval` is Hibernate-only", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "`@Version` on an entity field enables…", null,
                "<mark>Optimistic locking</mark> — JPA bumps the version on each flush and throws "
                + "`OptimisticLockException` on a stale update.",
                opt("Pessimistic row locking", false),
                opt("Optimistic locking via a version counter", true),
                opt("Audit logging", false),
                opt("Soft deletes", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "`SELECT … FOR UPDATE` is a…", null,
                "<mark>Pessimistic write lock</mark> — other transactions wait until this one commits or rolls back.",
                opt("Optimistic lock", false),
                opt("Pessimistic write lock", true),
                opt("Read-only hint", false),
                opt("Query-cache directive", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "A **dirty read** happens when…", null,
                "A transaction reads <mark>uncommitted</mark> data from another transaction that may still roll back.",
                opt("A transaction reads its own uncommitted changes", false),
                opt("A transaction reads another tx's uncommitted data", true),
                opt("Two transactions commit simultaneously", false),
                opt("A query returns `NULL`s", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "A **phantom read** happens when…", null,
                "Re-running the same range query returns <mark>extra rows</mark> because another tx inserted matching rows.",
                opt("A row's value changes between reads", false),
                opt("A range query returns extra rows on re-execution", true),
                opt("A row is deleted between reads", false),
                opt("A query returns a stale cached result", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "JDBC `autoCommit` defaults to…", null,
                "<mark>`true`</mark> — each statement is its own transaction until you call `setAutoCommit(false)`.",
                opt("`false`", false), opt("`true`", true),
                opt("`null`", false), opt("Driver-dependent — unspecified", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "What does `EXPLAIN` show?", null,
                "The <mark>query plan</mark> — join order, index usage, estimated rows and cost — used to diagnose slow queries.",
                opt("The SQL rewritten by the parser", false),
                opt("The execution plan + estimated cost", true),
                opt("The result set, prettier", false),
                opt("Database server logs", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "What is a **covering index**?", null,
                "An index that contains <mark>every column the query needs</mark>, so the engine never reads the base row.",
                opt("An index wrapping a foreign key", false),
                opt("An index that includes all columns the query needs", true),
                opt("A clustered index on the primary key", false),
                opt("An index spanning multiple tables", false));

        save(QuestionType.CODE_OUTPUT, Category.DATABASES,
                "Which named-parameter syntax is correct in JPQL?",
                """
                @Query("SELECT u FROM User u WHERE u.email = :email")
                User findByEmail(@Param("email") String email);""",
                "<mark>`:name`</mark> in the query plus `@Param(\"name\")` on the method parameter.",
                opt("`?email`", false), opt("`#email`", false),
                opt("`:email` + `@Param(\"email\")`", true), opt("`${email}`", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "`@Embeddable` is used to…", null,
                "Define a <mark>value object</mark> (e.g. `Address`, `Money`) whose fields are stored inline in the "
                + "owning entity's table.",
                opt("Embed a SQL fragment into a query", false),
                opt("Define a value object stored inline in the owner's table", true),
                opt("Embed a JSON object in a column", false),
                opt("Mark a class as a JPA entity", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "Default isolation level in most RDBMSs?", null,
                "<mark>`READ_COMMITTED`</mark> in PostgreSQL/Oracle/SQL Server; MySQL InnoDB defaults to `REPEATABLE_READ`.",
                opt("`READ_UNCOMMITTED`", false),
                opt("`READ_COMMITTED` (MySQL: `REPEATABLE_READ`)", true),
                opt("`SERIALIZABLE`", false),
                opt("No default — must be set", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "**MVCC** stands for…", null,
                "<mark>Multi-Version Concurrency Control</mark> — readers see a snapshot, writers create new row "
                + "versions, avoiding most read/write locks.",
                opt("Multi-Version Concurrency Control", true),
                opt("Master-View Cache Coordinator", false),
                opt("Mass-Volume Column Compression", false),
                opt("Materialized View Consistency Check", false));

        save(QuestionType.THEORETICAL, Category.DATABASES,
                "Which JPA annotation marks the primary key?", null,
                "<mark>`@Id`</mark>, usually paired with `@GeneratedValue` for auto-generation.",
                opt("`@Pk`", false), opt("`@Id`", true),
                opt("`@Key`", false), opt("`@Primary`", false));

        // ─────────────────────────────────────────────────────────────
        // MARKDOWN-FEATURE SHOWCASE + MULTI-SELECT
        // Together these exercise every toolbar feature: table, bullet &
        // numbered lists, link, blockquote, strikethrough, heading, italic.
        // ─────────────────────────────────────────────────────────────

        // Multi-select + bullet list + italic
        saveMulti(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "Which of these are **functional interfaces**? *Select all that apply.*", null,
                """
                A functional interface has **exactly one** abstract method:

                - `Runnable` → `run()`
                - `Callable<V>` → `call()`
                - `Comparator<T>` → `compare(a, b)` *(methods inherited from `Object` don't count)*

                `List<T>` declares many abstract methods, so it is *not* functional.""",
                opt("`Runnable`", true), opt("`Callable<V>`", true),
                opt("`Comparator<T>`", true), opt("`List<T>`", false));

        // Multi-select + bullet list
        saveMulti(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "Which are **unchecked** (`RuntimeException`) types? *Select all that apply.*", null,
                """
                Unchecked = subclasses of `RuntimeException`, not part of the method contract:

                - `NullPointerException` — unchecked
                - `IllegalArgumentException` — unchecked
                - `ArrayIndexOutOfBoundsException` — unchecked
                - `IOException` — **checked** (must be declared or caught)""",
                opt("`NullPointerException`", true), opt("`IllegalArgumentException`", true),
                opt("`ArrayIndexOutOfBoundsException`", true), opt("`IOException`", false));

        // Markdown table + inline code + bold
        save(QuestionType.THEORETICAL, Category.JAVA_CORE,
                "Which statement about `ArrayList` vs `LinkedList` is correct?", null,
                """
                | Operation | `ArrayList` | `LinkedList` |
                | --- | --- | --- |
                | Random access | **O(1)** | O(n) |
                | Insert at head | O(n) | **O(1)** |
                | Memory overhead | low | higher (node links) |

                Prefer `ArrayList` unless you insert or remove at the ends frequently.""",
                opt("`ArrayList` has O(1) random access; `LinkedList` has O(1) head insertion", true),
                opt("Both have O(1) random access", false),
                opt("`LinkedList` has O(1) random access", false),
                opt("`ArrayList` insertion at the head is O(1)", false));

        // Heading + numbered list + blockquote + strikethrough + link
        save(QuestionType.THEORETICAL, Category.SPRING,
                "What is the correct order of the Spring bean **creation** lifecycle?", null,
                """
                ## Bean creation order

                1. Instantiate the bean (constructor)
                2. Populate properties / inject dependencies
                3. Invoke `@PostConstruct`
                4. Bean is ready for use

                > Note: `@PreDestroy` runs on shutdown, ~~during creation~~.

                See the [Spring reference](https://docs.spring.io/spring-framework/reference/core/beans/factory-nature.html) for the full lifecycle.""",
                opt("Instantiate → populate properties → `@PostConstruct` → ready", true),
                opt("`@PostConstruct` → instantiate → populate → ready", false),
                opt("Populate properties → instantiate → ready", false),
                opt("Instantiate → `@PreDestroy` → ready", false));
    }

    /** One of the four answer options shown under a question. */
    private record Opt(String text, boolean correct) {}

    private static Opt opt(String text, boolean correct) {
        return new Opt(text, correct);
    }

    private void save(QuestionType type, Category cat, String text, String code, String why, Opt... opts) {
        Question q = new Question(text, code, cat, type, why);
        for (Opt o : opts) q.addOption(o.text(), o.correct());
        questions.save(q);
    }

    /** Same as {@link #save} but flags the question as multi-select ("select all that apply"). */
    private void saveMulti(QuestionType type, Category cat, String text, String code, String why, Opt... opts) {
        Question q = new Question(text, code, cat, type, why);
        q.setMultiSelect(true);
        for (Opt o : opts) q.addOption(o.text(), o.correct());
        questions.save(q);
    }
}
