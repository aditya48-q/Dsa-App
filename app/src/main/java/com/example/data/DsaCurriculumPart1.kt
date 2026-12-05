package com.example.data

import com.example.model.ChapterDef
import com.example.model.LearningPhase
import com.example.model.LessonDef
import com.example.model.LessonSection
import com.example.model.QuizQuestion

internal fun lesson(
    id: String,
    chapterId: String,
    order: Int,
    title: String,
    summary: String,
    minutes: Int,
    time: String,
    space: String,
    pattern: String,
    intuition: String,
    algorithm: String,
    code: String,
    pitfalls: String,
): LessonDef = LessonDef(
    id = id,
    chapterId = chapterId,
    orderIndex = order,
    title = title,
    summary = summary,
    estimatedMinutes = minutes,
    timeComplexity = time,
    spaceComplexity = space,
    keyPattern = pattern,
    sections = listOf(
        LessonSection("1. Core Intuition", intuition),
        LessonSection("2. Mechanics & Complexity", algorithm),
        LessonSection("3. Implementation Blueprint", "Study the canonical structure below and trace it on small inputs.", code),
        LessonSection("4. Pitfalls & Interview Tips", pitfalls),
    ),
)

internal object DsaCurriculumPart1 {
    val chapters: List<ChapterDef> = listOf(
        ChapterDef(
            id = "ch_01",
            number = 1,
            phase = LearningPhase.PHASE_1,
            title = "Time and Space Complexity",
            subtitle = "Asymptotic notation, recurrence analysis, and memory budgets",
            prerequisites = emptyList(),
            lessons = listOf(
                lesson(
                    "ch_01_l1", "ch_01", 1, "Asymptotic Notation (Big-O, Omega, Theta)",
                    "Measure algorithm growth independently of hardware speed.", 12, "O(1)..O(n!)", "O(1)", "Growth Bounds",
                    "Asymptotic analysis captures how runtime scales as input size n approaches infinity. Drop lower-order terms and constant factors to compare fundamental efficiency.",
                    "Big-O gives the upper bound (worst-case guarantee), Omega gives the lower bound, and Theta captures a tight bound. On competitive coding constraints (10^8 ops/sec), n <= 10^5 usually demands O(n log n) or better.",
                    "fun pairScan(nums: IntArray): Int {\n    var count = 0\n    for (i in nums.indices) {\n        for (j in i + 1 until nums.size) count++ // O(n^2)\n    }\n    return count\n}",
                    "Do not confuse O(N + M) with O(N) when two independent inputs exist. Always identify which variable dominates."
                ),
                lesson(
                    "ch_01_l2", "ch_01", 2, "Best, Average, and Worst-Case Analysis",
                    "Distinguish adversarial inputs from typical distributions.", 10, "Varies", "O(1)", "Case Bounds",
                    "Algorithms behave differently depending on input ordering. Linear search finds an element at index 0 in O(1) best case, but takes O(n) worst case.",
                    "Interviews emphasize worst-case bounds unless amortized or randomized expectations are discussed (like QuickSort average O(n log n) vs worst O(n^2)).",
                    "fun linearSearch(arr: IntArray, target: Int): Int {\n    for (i in arr.indices) if (arr[i] == target) return i\n    return -1 // Worst case: n comparisons\n}",
                    "When discussing hash maps, mention O(1) expected time vs O(n) worst-case hash collision degradation."
                ),
                lesson(
                    "ch_01_l3", "ch_01", 3, "Recurrence Relations & Master Theorem",
                    "Compute exact complexity of divide-and-conquer recursion.", 15, "T(n) = aT(n/b)+f(n)", "O(log n)", "Recursion Tree",
                    "Recursive algorithms split work into subproblems. Drawing a recursion tree sums work per level multiplied by tree depth.",
                    "For T(n) = aT(n/b) + O(n^d): compare log_b(a) with d. Binary search has a=1, b=2, d=0 -> O(log n). Merge sort has a=2, b=2, d=1 -> O(n log n).",
                    "// T(n) = 2T(n/2) + O(n) -> O(n log n)\n// T(n) = T(n-1) + O(1) -> O(n)\n// T(n) = 2T(n-1) + O(1) -> O(2^n)",
                    "Never forget recursion stack depth when quoting auxiliary space! Naive Fibonacci has O(2^n) time but O(n) stack space."
                ),
                lesson(
                    "ch_01_l4", "ch_01", 4, "Amortized Analysis",
                    "Understand why occasional expensive resizes stay O(1) per op.", 12, "O(1) amortized", "O(n)", "Potential Method",
                    "Dynamic arrays double capacity when full. One push may copy n items, yet n/2 previous pushes took O(1), averaging under 3 writes per insertion.",
                    "Use aggregate or accounting methods: charge 3 credits per append (1 for write, 2 saved for future copy). Applies to ArrayList, monotonic stacks, and DSU.",
                    "class DynamicBuffer {\n    private var arr = IntArray(2)\n    private var size = 0\n    fun add(x: Int) {\n        if (size == arr.size) arr = arr.copyOf(arr.size * 2)\n        arr[size++] = x\n    }\n}",
                    "Amortized O(1) is NOT worst-case O(1) per single call; real-time systems care about single-call latency spikes."
                ),
                lesson(
                    "ch_01_l5", "ch_01", 5, "Auxiliary Space & Time-Space Trade-offs",
                    "Balance memory allocation against runtime speedups.", 10, "O(n)", "O(1)..O(n)", "Space vs Time",
                    "Auxiliary space measures extra memory beyond the input. Hash maps trade O(n) space to turn O(n^2) lookups into O(n).",
                    "In-place algorithms modify input directly using O(1) extra space (e.g., two pointers, Dutch National Flag, Morris traversal).",
                    "fun hasDuplicate(nums: IntArray): Boolean {\n    val seen = HashSet<Int>(nums.size) // O(n) auxiliary space\n    return nums.any { !seen.add(it) }  // O(n) time\n}",
                    "Clarify whether output storage counts toward auxiliary space—usually interviewers exclude the required return buffer."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_01_1", "What is the time complexity of T(n) = 2T(n/2) + O(n)?", listOf("O(n)", "O(n log n)", "O(n^2)", "O(log n)"), 1, "By the Master Theorem with a=2, b=2, d=1, log_2(2) == d, yielding O(n log n)."),
                QuizQuestion("q_01_2", "Why is appending to a doubling dynamic array O(1) amortized?", listOf("Copying is free in RAM", "Resizes happen exponentially less often as size grows", "It uses a linked list internally", "Worst case is O(log n)"), 1, "Doubling capacity spreads O(n) copy cost across n/2 constant-time appends."),
                QuizQuestion("q_01_3", "What is the auxiliary space complexity of recursive DFS on a skewed binary tree of n nodes?", listOf("O(1)", "O(log n)", "O(n)", "O(n log n)"), 2, "A skewed tree has height n, requiring n active stack frames."),
            ),
        ),
        ChapterDef(
            id = "ch_02",
            number = 2,
            phase = LearningPhase.PHASE_1,
            title = "Mathematics and Bit Manipulation",
            subtitle = "Number theory essentials, prime sieves, and bit-level operations",
            prerequisites = listOf("ch_01"),
            lessons = listOf(
                lesson(
                    "ch_02_l1", "ch_02", 1, "Digit Extraction & Modular Arithmetic",
                    "Safely manipulate integers without overflow under modulo.", 12, "O(log10 n)", "O(1)", "Mod & Overflow",
                    "Extracting digits via n % 10 and n / 10 runs in O(log10 n). Always guard against 32-bit signed integer overflow before multiplying by 10.",
                    "Under modulo M (commonly 10^9+7): (a+b)%M, (a*b)%M distribute cleanly, while division requires modular inverse via Fermat's Little Theorem.",
                    "fun reverseInt(x: Int): Int {\n    var n = x; var rev = 0\n    while (n != 0) {\n        val d = n % 10; n /= 10\n        if (rev > Int.MAX_VALUE / 10 || rev < Int.MIN_VALUE / 10) return 0\n        rev = rev * 10 + d\n    }\n    return rev\n}",
                    "Watch out for negative modulo results in Kotlin/Java: (-7) % 10 == -7, not 3."
                ),
                lesson(
                    "ch_02_l2", "ch_02", 2, "GCD, LCM & Euclidean Algorithm",
                    "Compute greatest common divisor in logarithmic steps.", 10, "O(log min(a,b))", "O(1)", "Euclidean Reduction",
                    "gcd(a, b) = gcd(b, a % b) shrinks the larger value by at least half every two iterations.",
                    "Compute lcm(a, b) as (a / gcd(a, b)) * b to avoid intermediate multiplication overflow.",
                    "tailrec fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)\nfun lcm(a: Long, b: Long): Long = (a / gcd(a, b)) * b",
                    "Handle b == 0 and negative inputs via kotlin.math.abs before applying Euclidean reduction."
                ),
                lesson(
                    "ch_02_l3", "ch_02", 3, "Prime Numbers & Sieve of Eratosthenes",
                    "Test primality in O(sqrt n) and enumerate primes up to n.", 14, "O(n log log n)", "O(n)", "Prime Sieve",
                    "Every composite number n has a factor <= sqrt(n). For many queries up to N, marking multiples starting from p*p eliminates redundant work.",
                    "Sieve runs in O(n log log n) time and O(n) boolean array space, making it standard for prime counting and factorization precomputation.",
                    "fun countPrimes(n: Int): Int {\n    if (n <= 2) return 0\n    val isPrime = BooleanArray(n) { true }\n    isPrime[0] = false; isPrime[1] = false\n    var p = 2\n    while (p * p < n) {\n        if (isPrime[p]) for (m in p * p until n step p) isPrime[m] = false\n        p++\n    }\n    return isPrime.count { it }\n}",
                    "Use Long for p * p if n can exceed 46340 to prevent Int overflow."
                ),
                lesson(
                    "ch_02_l4", "ch_02", 4, "Bitwise Operators & Power-of-Two Tricks",
                    "Inspect, toggle, and clear individual bits in O(1).", 14, "O(1)", "O(1)", "Bit Primitives",
                    "Brian Kernighan's trick n & (n - 1) strips the lowest set bit. Thus a positive integer is a power of two iff (n & (n - 1)) == 0.",
                    "Key ops: check bit (n shr i) and 1, set bit n or (1 shl i), clear bit n and (1 shl i).inv(), isolate LSB via n and -n.",
                    "fun isPowerOfTwo(n: Int): Boolean = n > 0 && (n and (n - 1)) == 0\nfun countSetBits(x: Int): Int {\n    var n = x; var bits = 0\n    while (n != 0) { n = n and (n - 1); bits++ }\n    return bits\n}",
                    "In Kotlin, bitwise operators are infix words (and, or, xor, shl, shr, ushr) with different precedence than ==; always wrap in parentheses."
                ),
                lesson(
                    "ch_02_l5", "ch_02", 5, "XOR Properties & Bitmask Enumeration",
                    "Cancel duplicate pairs with XOR and represent subsets as integers.", 15, "O(n) / O(2^n)", "O(1)", "XOR Cancellation",
                    "XOR is associative, commutative, satisfies a ^ a = 0 and a ^ 0 = a. XORing an array where every element appears twice except one leaves the unique element.",
                    "For small n <= 20, an integer bitmask 0..(1 shl n)-1 cleanly enumerates all 2^n subsets without recursion.",
                    "fun singleNumber(nums: IntArray): Int = nums.fold(0) { acc, v -> acc xor v }",
                    "Remember arithmetic right shift (shr) preserves sign bit while unsigned shift (ushr) fills zeros."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_02_1", "What does the expression `n and (n - 1)` do for any positive integer n?", listOf("Doubles n", "Clears the lowest set bit of n", "Flips all bits of n", "Finds n % 2"), 1, "Subtracting 1 flips the lowest 1-bit and all trailing 0-bits, so ANDing clears that lowest set bit."),
                QuizQuestion("q_02_2", "What is the time complexity of the Sieve of Eratosthenes up to n?", listOf("O(n)", "O(n log log n)", "O(n sqrt(n))", "O(n^2)"), 1, "Summing n/p over primes yields O(n log log n)."),
                QuizQuestion("q_02_3", "Why does XOR find the unique number when all others appear twice?", listOf("a xor a == 0 and a xor 0 == a", "XOR sorts the array", "XOR overflows duplicates", "XOR only works on sorted inputs"), 0, "Pairs cancel to zero regardless of order due to commutativity and associativity."),
            ),
        ),
        ChapterDef(
            id = "ch_03",
            number = 3,
            phase = LearningPhase.PHASE_1,
            title = "Recursion and Backtracking",
            subtitle = "State-space trees, decision branching, pruning, and constraint solvers",
            prerequisites = listOf("ch_01"),
            lessons = listOf(
                lesson(
                    "ch_03_l1", "ch_03", 1, "Call Stack, Base Cases & Binary Exponentiation",
                    "Visualize recursion frames and halve exponents in O(log n).", 14, "O(log n)", "O(log n)", "Divide & Conquer",
                    "Every recursive function needs a shrinking subproblem and a base case that halts stack growth.",
                    "Binary exponentiation computes x^n by squaring: x^n = (x^(n/2))^2 for even n, cutting O(n) multiplications to O(log n).",
                    "fun fastPow(x: Double, n: Long): Double {\n    if (n == 0L) return 1.0\n    if (n < 0) return 1.0 / fastPow(x, -n)\n    val half = fastPow(x, n / 2)\n    return if (n % 2L == 0L) half * half else half * half * x\n}",
                    "Convert Int n to Long before negating to avoid overflow on Int.MIN_VALUE (-2^31)."
                ),
                lesson(
                    "ch_03_l2", "ch_03", 2, "Subsets & Pick / Not-Pick Trees",
                    "Generate power sets and handle duplicates by sorting.", 16, "O(n * 2^n)", "O(n)", "Include / Exclude",
                    "At each index, choose whether to include the element or skip it, yielding 2^n leaves.",
                    "To eliminate duplicate subsets when input has repeated elements, sort first and skip index i > start when nums[i] == nums[i - 1].",
                    "fun subsets(nums: IntArray): List<List<Int>> {\n    val res = mutableListOf<List<Int>>()\n    val path = mutableListOf<Int>()\n    fun dfs(idx: Int) {\n        res.add(path.toList())\n        for (i in idx until nums.size) {\n            path.add(nums[i]); dfs(i + 1); path.removeAt(path.lastIndex)\n        }\n    }\n    dfs(0); return res\n}",
                    "Always copy `path.toList()` when recording a solution; storing the mutable reference corrupts earlier answers."
                ),
                lesson(
                    "ch_03_l3", "ch_03", 3, "Combinations & Target Sum Search",
                    "Explore bounded combinations with pruning on remaining sum.", 16, "O(2^t)", "O(t)", "Choose-Explore-Unchoose",
                    "Combination Sum allows reusing index `i` (unlimited supply) or advancing to `i + 1` (single use).",
                    "Sorting candidates lets you break early as soon as `candidates[i] > remainingTarget`, dramatically pruning dead branches.",
                    "fun combSum(cands: IntArray, target: Int, start: Int, path: MutableList<Int>, out: MutableList<List<Int>>) {\n    if (target == 0) { out.add(path.toList()); return }\n    for (i in start until cands.size) {\n        if (cands[i] > target) break\n        path.add(cands[i]); combSum(cands, target - cands[i], i, path, out); path.removeAt(path.lastIndex)\n    }\n}",
                    "Never pass `start = 0` in combination loops or you will produce permutations instead of combinations."
                ),
                lesson(
                    "ch_03_l4", "ch_03", 4, "Palindrome Partitioning & String Branching",
                    "Split strings into valid prefixes recursively.", 15, "O(n * 2^n)", "O(n)", "Prefix Partition",
                    "From index `start`, try every end `i` where `s[start..i]` is a valid token (e.g., palindrome or dictionary word), then recurse on `i + 1`.",
                    "Precomputing a 2D palindrome DP table reduces each validity check from O(n) to O(1).",
                    "fun partition(s: String, start: Int, path: MutableList<String>, out: MutableList<List<String>>) {\n    if (start == s.length) { out.add(path.toList()); return }\n    for (end in start until s.length) {\n        if (isPal(s, start, end)) {\n            path.add(s.substring(start, end + 1))\n            partition(s, end + 1, path, out)\n            path.removeAt(path.lastIndex)\n        }\n    }\n}",
                    "Watch off-by-one errors with Kotlin `substring(start, end + 1)` since the end parameter is exclusive."
                ),
                lesson(
                    "ch_03_l5", "ch_03", 5, "Constraint Solving (N-Queens, Sudoku & Word Search)",
                    "Track occupied columns, diagonals, and visited cells in O(1).", 20, "O(N!)", "O(N)", "Constraint Pruning",
                    "Backtracking shines when invalid partial states can be rejected immediately before descending deeper.",
                    "In N-Queens, track cols, main diagonals (row - col + n), and anti-diagonals (row + col) with boolean arrays for O(1) conflict checks.",
                    "// Diagonal hashing for N-Queens:\n// colUsed[c], diag1[r - c + n], diag2[r + c]",
                    "Always restore board state (visited mark or placed char) on every return path, including early exits."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_03_1", "Why must we copy `path.toList()` before adding it to the results list in backtracking?", listOf("Kotlin forbids MutableList in List", "The shared path list mutates during backtracking", "It improves time complexity", "It sorts the subset"), 1, "Because backtracking pushes and pops on the same MutableList, storing it directly leaves all saved entries empty at the end."),
                QuizQuestion("q_03_2", "In N-Queens, which cells share the same anti-diagonal?", listOf("Same row + col", "Same row * col", "Same row % col", "Same col"), 0, "Moving down-left increases row by 1 and decreases col by 1, keeping row + col constant."),
                QuizQuestion("q_03_3", "How do we avoid duplicate combinations when the sorted input has repeated values?", listOf("Use a HashMap of arrays", "Skip i > start when nums[i] == nums[i - 1]", "Skip all odd indices", "Reverse the array"), 1, "Skipping adjacent duplicates at the same recursion level avoids generating identical branches."),
            ),
        ),
        ChapterDef(
            id = "ch_04",
            number = 4,
            phase = LearningPhase.PHASE_2,
            title = "Arrays and Matrices",
            subtitle = "Contiguous memory patterns, two pointers, prefix sums, Kadane & 2D grids",
            prerequisites = listOf("ch_01"),
            lessons = listOf(
                lesson(
                    "ch_04_l1", "ch_04", 1, "Array Traversal",
                    "Single-pass scans, invariant tracking, and max/min state.", 10, "O(n)", "O(1)", "Linear Scan",
                    "Contiguous array layout gives O(1) random access and CPU cache locality. Many problems reduce to maintaining running invariants in a single pass.",
                    "Track running best, second largest, or consecutive streak counters without extra arrays.",
                    "fun maxConsecutiveOnes(nums: IntArray): Int {\n    var cur = 0; var best = 0\n    for (v in nums) {\n        cur = if (v == 1) cur + 1 else 0\n        if (cur > best) best = cur\n    }\n    return best\n}",
                    "Check empty or single-element arrays before initializing `max` to 0 when negative numbers are allowed."
                ),
                lesson(
                    "ch_04_l2", "ch_04", 2, "Insertion and Deletion",
                    "In-place compaction, shifting costs, and cyclic reversals.", 12, "O(n)", "O(1)", "In-Place Compaction",
                    "Inserting or deleting in the middle shifts O(n) elements. Maintain a slow `write` pointer to filter or deduplicate an array in-place in O(n) time.",
                    "Array rotation by k steps uses three in-place reversals: reverse all, reverse first k, reverse remaining n-k.",
                    "fun moveZeroes(nums: IntArray) {\n    var write = 0\n    for (read in nums.indices) {\n        if (nums[read] != 0) {\n            val tmp = nums[write]; nums[write] = nums[read]; nums[read] = tmp\n            write++\n        }\n    }\n}",
                    "Always normalize rotation counts with `k %= n` and guard against `n == 0`."
                ),
                lesson(
                    "ch_04_l3", "ch_04", 3, "Two Pointers",
                    "Eliminate nested loops on sorted arrays and 3-way partitions.", 15, "O(n)", "O(1)", "Converging / Partition",
                    "When an array is sorted, moving left rightwards increases the sum and moving right leftwards decreases it, finding pairs in O(n).",
                    "Dutch National Flag uses three pointers (low, mid, high) to sort 0s, 1s, and 2s in a single pass.",
                    "fun sortColors(nums: IntArray) {\n    var lo = 0; var mid = 0; var hi = nums.lastIndex\n    while (mid <= hi) when (nums[mid]) {\n        0 -> { val t = nums[lo]; nums[lo++] = nums[mid]; nums[mid++] = t }\n        1 -> mid++\n        else -> { val t = nums[mid]; nums[mid] = nums[hi]; nums[hi--] = t }\n    }\n}",
                    "In Dutch National Flag, do NOT increment `mid` when swapping with `hi`, because the incoming element from `hi` is uninspected."
                ),
                lesson(
                    "ch_04_l4", "ch_04", 4, "Sliding Window",
                    "Maintain dynamic subarray state as window boundaries slide.", 16, "O(n)", "O(1)..O(k)", "Window Invariant",
                    "Instead of recomputing subarray sums or counts from scratch, add the entering right element and remove the leaving left element.",
                    "For non-negative numbers, expand right to grow the sum and shrink left while sum exceeds target. Each element enters and leaves at most once -> O(n).",
                    "fun longestSubarraySumLE(nums: IntArray, k: Int): Int {\n    var l = 0; var sum = 0; var best = 0\n    for (r in nums.indices) {\n        sum += nums[r]\n        while (sum > k && l <= r) sum -= nums[l++]\n        best = maxOf(best, r - l + 1)\n    }\n    return best\n}",
                    "Sliding window breaks on negative numbers for sum == k! Use Prefix Sum + HashMap when negatives exist."
                ),
                lesson(
                    "ch_04_l5", "ch_04", 5, "Prefix Sum",
                    "Answer range sums in O(1) and count subarrays summing to k.", 15, "O(n)", "O(n)", "Prefix + HashMap",
                    "Prefix array P[i] stores sum of first i elements, so sum(l..r) = P[r+1] - P[l].",
                    "To count subarrays with sum == k (even with negatives!), count how many times `curSum - k` appeared in a frequency map seeded with `{0 -> 1}`.",
                    "fun subarraySum(nums: IntArray, k: Int): Int {\n    val freq = hashMapOf(0 to 1)\n    var sum = 0; var ans = 0\n    for (v in nums) {\n        sum += v\n        ans += freq[sum - k] ?: 0\n        freq[sum] = (freq[sum] ?: 0) + 1\n    }\n    return ans\n}",
                    "Forgetting the seed `freq[0] = 1` misses every valid subarray starting at index 0."
                ),
                lesson(
                    "ch_04_l6", "ch_04", 6, "Kadane's Algorithm",
                    "Find maximum subarray sum in O(n) by resetting negative prefixes.", 14, "O(n)", "O(1)", "Local vs Global Max",
                    "If the running subarray sum ending before index i is negative, starting fresh at nums[i] is always strictly better.",
                    "Track `cur = max(nums[i], cur + nums[i])` and `best = max(best, cur)`. Works cleanly even if every element is negative.",
                    "fun maxSubArray(nums: IntArray): Int {\n    var cur = nums[0]; var best = nums[0]\n    for (i in 1 until nums.size) {\n        cur = maxOf(nums[i], cur + nums[i])\n        best = maxOf(best, cur)\n    }\n    return best\n}",
                    "Never initialize `best = 0` when all array elements might be negative; initialize to `nums[0]`."
                ),
                lesson(
                    "ch_04_l7", "ch_04", 7, "Matrix Transformations & Spiral Traversal",
                    "Rotate images in-place and walk 2D boundaries cleanly.", 14, "O(m * n)", "O(1)", "2D Boundary Pointers",
                    "Rotating an n x n matrix 90 degrees clockwise decomposes cleanly into two O(1)-space operations: transpose across main diagonal, then reverse each row.",
                    "Spiral traversal shrinks four bounds (`top, bottom, left, right`), checking `top <= bottom` and `left <= right` before the bottom and left sweeps.",
                    "fun rotate90(m: Array<IntArray>) {\n    val n = m.size\n    for (r in 0 until n) for (c in r + 1 until n) {\n        val t = m[r][c]; m[r][c] = m[c][r]; m[c][r] = t\n    }\n    for (row in m) row.reverse()\n}",
                    "In Set Matrix Zeroes, use row 0 and col 0 as markers, but store col 0's own zero flag in a separate variable so cell (0,0) does not collide."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_04_1", "When should you prefer Prefix Sum + HashMap over Sliding Window for subarray sum == k?", listOf("When the array is sorted", "When the array can contain negative numbers", "When k == 0 only", "When space must be O(1)"), 1, "Negative numbers break window monotonicity, so Prefix Sum + HashMap is required."),
                QuizQuestion("q_04_2", "How do you rotate an N x N matrix 90 degrees clockwise in-place?", listOf("Reverse columns then rows", "Transpose then reverse each row", "Swap diagonals only", "Sort each row"), 1, "Transposing maps (r,c) to (c,r), and reversing each row maps (c,r) to (c, n-1-r)."),
                QuizQuestion("q_04_3", "In Kadane's algorithm, what should `best` be initialized to?", listOf("0", "nums[0]", "nums.size", "Int.MAX_VALUE"), 1, "Initializing to nums[0] guarantees correct output when all numbers are negative."),
            ),
        ),
        ChapterDef(
            id = "ch_05",
            number = 5,
            phase = LearningPhase.PHASE_2,
            title = "Strings",
            subtitle = "Immutability, character frequency maps, palindromes, and parsing",
            prerequisites = listOf("ch_04"),
            lessons = listOf(
                lesson(
                    "ch_05_l1", "ch_05", 1, "String Immutability & StringBuilder Patterns",
                    "Avoid O(n^2) concatenation and reverse words cleanly.", 12, "O(n)", "O(n)", "Mutable Buffer",
                    "JVM/Kotlin strings are immutable: concatenating inside a loop copies the entire string each time (O(n^2)). Always accumulate in a `StringBuilder`.",
                    "Reverse Words in a String scans from right to left skipping duplicate spaces, appending word slices in O(n) time.",
                    "fun reverseWords(s: String): String {\n    val out = StringBuilder()\n    var i = s.lastIndex\n    while (i >= 0) {\n        while (i >= 0 && s[i] == ' ') i--\n        if (i < 0) break\n        val end = i\n        while (i >= 0 && s[i] != ' ') i--\n        if (out.isNotEmpty()) out.append(' ')\n        out.append(s, i + 1, end + 1)\n    }\n    return out.toString()\n}",
                    "Watch out for leading, trailing, and multiple internal spaces when tokenizing manually."
                ),
                lesson(
                    "ch_05_l2", "ch_05", 2, "Frequency Arrays, Anagrams & Isomorphism",
                    "Use fixed 26/128-element arrays for O(1)-space character counts.", 13, "O(n)", "O(1)", "Alphabet Buckets",
                    "For lowercase ASCII strings, `IntArray(26)` outperforms `HashMap<Char, Int>` with zero boxing overhead.",
                    "Isomorphic Strings require a bijection: verify BOTH `s -> t` and `t -> s` mappings so two characters in `s` never map to the same char in `t`.",
                    "fun isAnagram(s: String, t: String): Boolean {\n    if (s.length != t.length) return false\n    val freq = IntArray(26)\n    for (i in s.indices) { freq[s[i] - 'a']++; freq[t[i] - 'a']-- }\n    return freq.all { it == 0 }\n}",
                    "Ask whether inputs are strictly lowercase ASCII or full Unicode before choosing IntArray(26) vs HashMap."
                ),
                lesson(
                    "ch_05_l3", "ch_05", 3, "Expand-Around-Center Palindromes",
                    "Find longest palindromic substrings in O(n^2) time and O(1) space.", 14, "O(n^2)", "O(1)", "Center Expansion",
                    "Every palindrome mirrors around its center. There are 2n - 1 possible centers: n single characters (odd) and n - 1 adjacent pairs (even).",
                    "Expanding two pointers outward from each center avoids the O(n^2) space table of naive DP.",
                    "fun expand(s: String, l0: Int, r0: Int): IntRange {\n    var l = l0; var r = r0\n    while (l >= 0 && r < s.length && s[l] == s[r]) { l--; r++ }\n    return (l + 1) until r\n}",
                    "Do not forget even-length centers `(i, i + 1)`—missing them fails on strings like `cbbd`."
                ),
                lesson(
                    "ch_05_l4", "ch_05", 4, "Rotation Checks & Prefix Scans",
                    "Check cyclic shifts via doubling and compute longest common prefix.", 11, "O(n)", "O(n)", "Doubled String Trick",
                    "String `goal` is a rotation of `s` iff `s.length == goal.length` and `goal` is a substring of `s + s`.",
                    "For Longest Common Prefix, either scan character column-by-column or sort the array and compare only the first and last strings.",
                    "fun rotateString(s: String, goal: String): Boolean =\n    s.length == goal.length && (s + s).contains(goal)",
                    "Always verify equal lengths before `(s + s).contains(goal)`, otherwise shorter substrings cause false positives."
                ),
                lesson(
                    "ch_05_l5", "ch_05", 5, "Deterministic Parsing (atoi & Roman Numerals)",
                    "Build clean state machines for numeric string parsing.", 13, "O(n)", "O(1)", "State Machine",
                    "Parsing tasks like `atoi` follow strict ordered phases: skip spaces -> optional sign -> digits with saturation clamp.",
                    "Roman to Integer adds value unless the current numeral is smaller than the next numeral (e.g., IV = -1 + 5).",
                    "fun parseSign(s: String, idx: Int): Pair<Int, Int> = when {\n    idx < s.length && s[idx] == '-' -> -1 to idx + 1\n    idx < s.length && s[idx] == '+' -> 1 to idx + 1\n    else -> 1 to idx\n}",
                    "Clamp overflow BEFORE multiplying by 10 in `atoi` to match 32-bit signed limits accurately."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_05_1", "Why is repeated `str += char` inside a loop of length n slow on the JVM?", listOf("Char takes 64 bits", "Strings are immutable so each append copies O(k) characters, totaling O(n^2)", "Loops cannot mutate variables", "It allocates a HashMap"), 1, "Creating a new string copy on each step yields 1 + 2 + ... + n = O(n^2) time."),
                QuizQuestion("q_05_2", "How many possible palindrome centers exist in a string of length n?", listOf("n", "2n - 1", "n^2", "n / 2"), 1, "There are n odd-length centers and n - 1 even-length centers between adjacent characters."),
                QuizQuestion("q_05_3", "What condition checks if `goal` is a rotation of `s`?", listOf("s.reversed() == goal", "s.length == goal.length && (s + s).contains(goal)", "s.toSet() == goal.toSet()", "s.first() == goal.last()"), 1, "Concatenating s with itself contains every cyclic shift of length s.length."),
            ),
        ),
        ChapterDef(
            id = "ch_06",
            number = 6,
            phase = LearningPhase.PHASE_2,
            title = "Searching and Sorting",
            subtitle = "Binary search templates, rotated arrays, search on answers & O(n log n) sorts",
            prerequisites = listOf("ch_04"),
            lessons = listOf(
                lesson(
                    "ch_06_l1", "ch_06", 1, "Binary Search Basics & Overflow-Safe Midpoint",
                    "Halve monotonic search spaces cleanly without infinite loops.", 14, "O(log n)", "O(1)", "Halving Invariant",
                    "Binary search eliminates half the remaining candidates on every comparison whenever a sorted or monotonic predicate holds.",
                    "Always compute `mid = lo + (hi - lo) / 2` to avoid Int overflow. Pick ONE loop invariant (`lo <= hi` closed or `lo < hi` half-open) and stick to it.",
                    "fun binarySearch(nums: IntArray, target: Int): Int {\n    var lo = 0; var hi = nums.lastIndex\n    while (lo <= hi) {\n        val mid = lo + (hi - lo) / 2\n        when {\n            nums[mid] == target -> return mid\n            nums[mid] < target -> lo = mid + 1\n            else -> hi = mid - 1\n        }\n    }\n    return -1\n}",
                    "Never write `lo = mid` with `mid = (lo + hi) / 2` in a `lo < hi` loop—it hangs when `hi == lo + 1`."
                ),
                lesson(
                    "ch_06_l2", "ch_06", 2, "Lower Bound, Upper Bound & Rotated Sorted Arrays",
                    "Locate first/last positions and pivot halves in rotated arrays.", 16, "O(log n)", "O(1)", "Sorted-Half Check",
                    "Lower bound finds the first index where `nums[i] >= target`. Upper bound finds the first index where `nums[i] > target`.",
                    "In a rotated sorted array, at least one half (`lo..mid` or `mid..hi`) is guaranteed sorted. Check whether target lies inside the sorted half to decide which side to discard.",
                    "fun lowerBound(nums: IntArray, target: Int): Int {\n    var lo = 0; var hi = nums.size\n    while (lo < hi) {\n        val mid = lo + (hi - lo) / 2\n        if (nums[mid] < target) lo = mid + 1 else hi = mid\n    }\n    return lo\n}",
                    "When rotated arrays allow duplicates (LC 81), shrink `lo++` and `hi--` whenever `nums[lo] == nums[mid] == nums[hi]`."
                ),
                lesson(
                    "ch_06_l3", "ch_06", 3, "Binary Search on Answers",
                    "Optimize min-of-max or max-of-min problems over a feasible range.", 18, "O(n log R)", "O(1)", "Feasibility Predicate",
                    "Whenever a feasibility predicate `canFinish(mid)` is monotonic (false..false, true..true), binary search the answer space `[minAns..maxAns]` instead of the input array.",
                    "Examples: Koko Eating Bananas, Capacity to Ship Packages, Split Array Largest Sum, Minimum Days for m Bouquets.",
                    "fun minFeasible(loInit: Int, hiInit: Int, ok: (Int) -> Boolean): Int {\n    var lo = loInit; var hi = hiInit\n    while (lo < hi) {\n        val mid = lo + (hi - lo) / 2\n        if (ok(mid)) hi = mid else lo = mid + 1\n    }\n    return lo\n}",
                    "Carefully derive tight `lo` and `hi` bounds—setting `lo = 0` when dividing by speed causes DivideByZero!"
                ),
                lesson(
                    "ch_06_l4", "ch_06", 4, "Binary Search in 2D Matrices",
                    "Treat flattened sorted matrices as 1D or use staircase search.", 14, "O(log(mn)) / O(m+n)", "O(1)", "Coordinate Mapping",
                    "If each row's first item exceeds the previous row's last item (LC 74), map 1D index `mid` to `(mid / cols, mid % cols)` for O(log(m*n)).",
                    "If rows and columns are independently sorted (LC 240), start at top-right: move left if too big, down if too small in O(m + n).",
                    "fun searchMatrix(m: Array<IntArray>, target: Int): Boolean {\n    val rows = m.size; val cols = m[0].size\n    var lo = 0; var hi = rows * cols - 1\n    while (lo <= hi) {\n        val mid = lo + (hi - lo) / 2\n        val v = m[mid / cols][mid % cols]\n        when { v == target -> return true; v < target -> lo = mid + 1; else -> hi = mid - 1 }\n    }\n    return false\n}",
                    "Remember `mid / cols` is the ROW and `mid % cols` is the COLUMN—swapping `rows` for `cols` is a classic bug."
                ),
                lesson(
                    "ch_06_l5", "ch_06", 5, "Merge Sort, Quick Sort & Sorting Stability",
                    "Compare divide-and-conquer sorts, stability, and inversion counting.", 18, "O(n log n)", "O(n) / O(log n)", "Divide & Merge",
                    "Merge Sort guarantees O(n log n) worst-case time and stability (preserving relative order of equal keys), and directly enables counting inversions / reverse pairs.",
                    "Quick Sort sorts in-place in O(log n) stack space on average; randomized pivot selection avoids O(n^2) degradation on sorted inputs.",
                    "fun mergeSort(a: IntArray, tmp: IntArray, l: Int, r: Int) {\n    if (l >= r) return\n    val m = l + (r - l) / 2\n    mergeSort(a, tmp, l, m); mergeSort(a, tmp, m + 1, r)\n    var i = l; var j = m + 1; var k = l\n    while (i <= m && j <= r) tmp[k++] = if (a[i] <= a[j]) a[i++] else a[j++]\n    while (i <= m) tmp[k++] = a[i++]; while (j <= r) tmp[k++] = a[j++]\n    for (idx in l..r) a[idx] = tmp[idx]\n}",
                    "In Merge Sort stability depends on `<=` (not `<`) when picking from the left half."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_06_1", "Why is `lo + (hi - lo) / 2` preferred over `(lo + hi) / 2`?", listOf("Faster division", "Prevents 32-bit integer overflow when lo + hi > Int.MAX_VALUE", "Works on unsorted arrays", "Avoids floating point"), 1, "Adding two large positive Ints can overflow to negative, causing ArrayIndexOutOfBoundsException."),
                QuizQuestion("q_06_2", "When can Binary Search on Answers be applied?", listOf("Only on linked lists", "Whenever the feasibility check is monotonic across the answer range", "Only when n < 1000", "Only on prime numbers"), 1, "Monotonicity guarantees all answers on one side of the optimum are feasible and the other side infeasible."),
                QuizQuestion("q_06_3", "Which sorting algorithm guarantees O(n log n) worst-case time AND stability?", listOf("Quick Sort", "Heap Sort", "Merge Sort", "Selection Sort"), 2, "Merge Sort always splits evenly and preserves equal-element order when merging with <=."),
            ),
        ),
        ChapterDef(
            id = "ch_07",
            number = 7,
            phase = LearningPhase.PHASE_2,
            title = "Linked Lists",
            subtitle = "Pointer rewiring, Floyd's tortoise-hare, reversals, and deep cloning",
            prerequisites = listOf("ch_04"),
            lessons = listOf(
                lesson(
                    "ch_07_l1", "ch_07", 1, "Singly & Doubly Linked Lists + Dummy Sentinel",
                    "Eliminate head edge cases using a dummy sentinel node.", 12, "O(1) insert/del", "O(1)", "Dummy Head",
                    "Linked lists excel at O(1) splice/delete given a predecessor pointer, at the cost of O(n) random access.",
                    "A dummy node pointing to `head` unifies inserting or deleting at position 0 with every other position.",
                    "class ListNode(var `val`: Int, var next: ListNode? = null)\nfun removeNthFromEnd(head: ListNode?, n: Int): ListNode? {\n    val dummy = ListNode(0, head)\n    var fast: ListNode? = dummy; var slow: ListNode? = dummy\n    repeat(n + 1) { fast = fast?.next }\n    while (fast != null) { fast = fast?.next; slow = slow?.next }\n    slow?.next = slow?.next?.next\n    return dummy.next\n}",
                    "Always return `dummy.next` rather than the original `head`, which may have been deleted."
                ),
                lesson(
                    "ch_07_l2", "ch_07", 2, "Fast & Slow Pointers (Middle & Floyd's Cycle)",
                    "Find list midpoints and cycle entry nodes in O(1) space.", 15, "O(n)", "O(1)", "Tortoise & Hare",
                    "Advancing `fast` by 2 and `slow` by 1 places `slow` at the middle when `fast` reaches the end, and guarantees collision if a cycle exists.",
                    "After collision in Floyd's algorithm, reset one pointer to `head` and move both by 1; they meet at the exact cycle start node.",
                    "fun detectCycle(head: ListNode?): ListNode? {\n    var s = head; var f = head\n    while (f?.next != null) {\n        s = s?.next; f = f.next?.next\n        if (s == f) {\n            var p = head\n            while (p != s) { p = p?.next; s = s?.next }\n            return p\n        }\n    }\n    return null\n}",
                    "Use structural reference equality (`===` or default object `==` on non-data class) rather than comparing node values."
                ),
                lesson(
                    "ch_07_l3", "ch_07", 3, "In-Place Reversal & Reverse in K-Groups",
                    "Flip next pointers iteratively with three pointers.", 16, "O(n)", "O(1)", "prev / curr / next",
                    "Save `next = curr.next` before redirecting `curr.next = prev`, then shift `prev = curr` and `curr = next`.",
                    "For Reverse in K-Groups, verify k nodes remain before reversing the segment, then stitch the previous group tail to the new group head.",
                    "fun reverseList(head: ListNode?): ListNode? {\n    var prev: ListNode? = null; var curr = head\n    while (curr != null) {\n        val nxt = curr.next; curr.next = prev\n        prev = curr; curr = nxt\n    }\n    return prev\n}",
                    "Drawing a 3-node diagram before coding prevents losing the tail reference or creating accidental 2-node cycles."
                ),
                lesson(
                    "ch_07_l4", "ch_07", 4, "Merge Sort on Linked Lists & Intersection",
                    "Sort lists in O(n log n) and align unequal lengths with pointer swap.", 15, "O(n log n)", "O(log n)", "Split & Merge",
                    "Linked list Merge Sort finds the middle, severs `mid.next = null`, sorts both halves, and merges sorted lists cleanly.",
                    "For Intersection of Two Linked Lists, when pointer A hits null redirect it to headB (and B to headA); both travel lenA + lenB and meet at the intersection.",
                    "fun getIntersection(headA: ListNode?, headB: ListNode?): ListNode? {\n    var a = headA; var b = headB\n    while (a !== b) {\n        a = if (a == null) headB else a.next\n        b = if (b == null) headA else b.next\n    }\n    return a\n}",
                    "When splitting a list for Merge Sort, start `fast = head.next` so a 2-node list splits 1+1 instead of looping infinitely."
                ),
                lesson(
                    "ch_07_l5", "ch_07", 5, "Deep Copy with Random Pointer & Addition",
                    "Clone arbitrary pointer graphs via interleaving or HashMap.", 15, "O(n)", "O(1) / O(n)", "Interleave Clone",
                    "Interleaving clones (`A -> A' -> B -> B'`) lets `A'.random = A.random?.next` in O(1) extra space, followed by unweaving original and cloned lists.",
                    "Add Two Numbers traverses both lists with a running `carry` while `l1 != null || l2 != null || carry != 0`.",
                    "// Interleave step 1: insert copy after each original\n// Step 2: copy.random = orig.random?.next\n// Step 3: detach copy chain and restore original chain",
                    "Always restore the original list's `next` pointers during unweaving; mutating the caller's input fails strict judges."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_07_1", "After slow and fast pointers collide inside a linked list cycle, how do you find the cycle start node?", listOf("Double fast's speed", "Reset one pointer to head and advance both by 1 step", "Reverse the list", "Count total nodes"), 1, "Distance from head to cycle entry equals remaining distance from meeting point to entry modulo cycle length."),
                QuizQuestion("q_07_2", "Why use a dummy sentinel node on linked list modifications?", listOf("It halves memory usage", "It eliminates special-case logic when head changes or is deleted", "It turns O(n) lookup into O(1)", "It prevents cycles"), 1, "Every real node including head now has a non-null predecessor."),
                QuizQuestion("q_07_3", "In Merge Sort on a 2-node linked list, what happens if you do not sever the left half before recursing?", listOf("O(1) sort", "Infinite recursion / StackOverflowError", "Only last node sorts", "NullPointerException"), 1, "Without setting leftTail.next = null, the left subproblem remains length 2 forever."),
            ),
        ),
        ChapterDef(
            id = "ch_08",
            number = 8,
            phase = LearningPhase.PHASE_2,
            title = "Stacks and Queues",
            subtitle = "LIFO/FIFO mechanics, monotonic stacks, sliding deques & LRU/LFU caches",
            prerequisites = listOf("ch_07"),
            lessons = listOf(
                lesson(
                    "ch_08_l1", "ch_08", 1, "Stack & Queue Fundamentals + Min Stack",
                    "Implement stacks, queues, and O(1) minimum queries.", 13, "O(1) ops", "O(n)", "Auxiliary State",
                    "Stacks enforce LIFO (nested scopes, DFS, undo) while Queues enforce FIFO (BFS, scheduling). In Kotlin prefer `ArrayDeque` over legacy `java.util.Stack`.",
                    "Min Stack pairs each pushed value with the running minimum at that height so `getMin()` runs in O(1).",
                    "class MinStack {\n    private val st = ArrayDeque<Pair<Int, Int>>()\n    fun push(v: Int) {\n        val mn = if (st.isEmpty()) v else minOf(v, st.last().second)\n        st.addLast(v to mn)\n    }\n    fun pop() = st.removeLast()\n    fun getMin(): Int = st.last().second\n}",
                    "Check `st.isEmpty()` before peeking or popping on mismatched closing brackets."
                ),
                lesson(
                    "ch_08_l2", "ch_08", 2, "Monotonic Stack (Next Greater & Histogram)",
                    "Find nearest smaller/greater boundaries in O(n) amortized.", 18, "O(n)", "O(n)", "Monotonic Invariant",
                    "Maintain a stack whose elements stay strictly increasing or decreasing. Each element is pushed once and popped at most once -> O(n) total.",
                    "Largest Rectangle in Histogram pops taller bars whenever a shorter bar arrives, computing width using the new stack top as the left boundary.",
                    "fun nextGreater(nums: IntArray): IntArray {\n    val ans = IntArray(nums.size) { -1 }\n    val st = ArrayDeque<Int>()\n    for (i in nums.indices) {\n        while (st.isNotEmpty() && nums[st.last()] < nums[i]) {\n            ans[st.removeLast()] = nums[i]\n        }\n        st.addLast(i)\n    }\n    return ans\n}",
                    "Store INDICES (not values) on monotonic stacks so you can compute spans, widths, and duplicate-safe tie-breaking (`<` vs `<=`)."
                ),
                lesson(
                    "ch_08_l3", "ch_08", 3, "Monotonic Deque (Sliding Window Maximum)",
                    "Track window extrema in O(1) amortized per slide.", 15, "O(n)", "O(k)", "Decreasing Deque",
                    "Keep candidate indices in a decreasing deque: pop from back while incoming value is >= back, pop from front if out of window `[i-k+1..i]`.",
                    "The front of the deque always holds the index of the maximum element in the current window.",
                    "fun maxSlidingWindow(nums: IntArray, k: Int): IntArray {\n    val dq = ArrayDeque<Int>(); val res = IntArray(nums.size - k + 1)\n    for (i in nums.indices) {\n        while (dq.isNotEmpty() && dq.first() <= i - k) dq.removeFirst()\n        while (dq.isNotEmpty() && nums[dq.last()] <= nums[i]) dq.removeLast()\n        dq.addLast(i)\n        if (i >= k - 1) res[i - k + 1] = nums[dq.first()]\n    }\n    return res\n}",
                    "Evict expired indices from the FRONT and dominated values from the BACK—mixing ends breaks the invariant."
                ),
                lesson(
                    "ch_08_l4", "ch_08", 4, "Trapping Rain Water & Subarray Contributions",
                    "Compute water or subarray min/max sums via boundaries.", 16, "O(n)", "O(1) / O(n)", "Contribution Technique",
                    "Water at index i equals `min(leftMax, rightMax) - height[i]`. Two pointers track `leftMax` and `rightMax` in O(1) space.",
                    "For Sum of Subarray Minimums, each element `a[i]` is the minimum for `(i - prevSmaller) * (nextSmallerOrEq - i)` subarrays.",
                    "// Contribution formula for subarray minimums:\n// leftSpan = i - prevLess[i]\n// rightSpan = nextLessOrEqual[i] - i\n// total += a[i] * leftSpan * rightSpan",
                    "Use strict `<` on one side and `<=` on the other side when handling equal elements to avoid double-counting identical minimums."
                ),
                lesson(
                    "ch_08_l5", "ch_08", 5, "LRU & LFU Cache Design",
                    "Combine HashMap with Doubly Linked List for O(1) eviction.", 18, "O(1)", "O(capacity)", "HashMap + DLL",
                    "LRU Cache maps key -> DLL node. Every `get` or `put` detaches the node and moves it to the head; overflow evicts `tail.prev` in O(1).",
                    "LFU Cache adds a map of `freq -> DLL` plus `minFreq` so the least frequently (and least recently) used item is evicted in O(1).",
                    "// LRU core operations (all O(1)):\n// removeNode(node): node.prev.next = node.next; node.next.prev = node.prev\n// insertFront(node): place right after dummyHead",
                    "When updating an existing key in LRU `put`, remember to update its value AND move it to the front without evicting."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_08_1", "Why is a monotonic stack algorithm O(n) despite having a while-loop inside a for-loop?", listOf("The stack size is bounded by 10", "Each element is pushed once and popped at most once", "It skips half the array", "It uses binary search"), 1, "Total pushes <= n and total pops <= n, giving <= 2n stack operations."),
                QuizQuestion("q_08_2", "Which two data structures combine to give O(1) get and put in an LRU Cache?", listOf("Binary Tree + Stack", "HashMap + Doubly Linked List", "Heap + Array", "Trie + Queue"), 1, "HashMap provides O(1) node lookup while Doubly Linked List gives O(1) detach and move-to-front."),
                QuizQuestion("q_08_3", "In Sliding Window Maximum, where is the current maximum located in the monotonic deque?", listOf("At the back", "At the front", "At the middle", "Nowhere—must scan deque"), 1, "Because smaller elements behind a larger value are popped, the front is always the largest active element."),
            ),
        ),
        ChapterDef(
            id = "ch_09",
            number = 9,
            phase = LearningPhase.PHASE_3,
            title = "Sliding Window and Two Pointers",
            subtitle = "Variable-size windows, at-most-K reductions, and substring frequency windows",
            prerequisites = listOf("ch_04", "ch_05"),
            lessons = listOf(
                lesson(
                    "ch_09_l1", "ch_09", 1, "Fixed-Size Sliding Window",
                    "Maintain rolling metrics across constant-width k windows.", 11, "O(n)", "O(1)", "Fixed k Slide",
                    "Compute the initial window `[0..k-1]`, then at each step `r >= k` add `a[r]` and subtract `a[r - k]`.",
                    "Maximum Points from Cards flips the problem: picking k from both ends equals minimizing a contiguous middle subarray of length `n - k`.",
                    "fun maxWindowSum(nums: IntArray, k: Int): Int {\n    var sum = 0\n    for (i in 0 until k) sum += nums[i]\n    var best = sum\n    for (r in k until nums.size) {\n        sum += nums[r] - nums[r - k]\n        if (sum > best) best = sum\n    }\n    return best\n}",
                    "Handle edge case `k == nums.size` where the inner window length is 0."
                ),
                lesson(
                    "ch_09_l2", "ch_09", 2, "Variable-Size Shrinking Windows",
                    "Expand right to include, shrink left until validity returns.", 15, "O(n)", "O(charset)", "Expand & Shrink",
                    "For Longest Substring Without Repeating Characters, store the last seen index of each char and jump `left = max(left, lastSeen[c] + 1)`.",
                    "For Longest Repeating Character Replacement, a window is valid when `windowLen - maxFreq <= k`.",
                    "fun lengthOfLongestSubstring(s: String): Int {\n    val last = IntArray(128) { -1 }\n    var l = 0; var best = 0\n    for (r in s.indices) {\n        val idx = s[r].code\n        if (last[idx] >= l) l = last[idx] + 1\n        last[idx] = r\n        best = maxOf(best, r - l + 1)\n    }\n    return best\n}",
                    "Ensure `l` only ever moves FORWARD (`maxOf(l, last[c] + 1)`), never backward into stale indices."
                ),
                lesson(
                    "ch_09_l3", "ch_09", 3, "The At-Most-K Counting Trick",
                    "Count subarrays with EXACTLY K distinct items or sum == K.", 16, "O(n)", "O(k)", "Exact(K) = AtMost(K) - AtMost(K-1)",
                    "Shrinking directly for `exact == K` fails when multiple valid left boundaries exist. Instead count `atMost(K)` where every right endpoint adds `r - l + 1` valid subarrays.",
                    "Then `exactly(K) = atMost(K) - atMost(K - 1)` solves Binary Subarrays With Sum, Nice Subarrays, and Subarrays with K Different Integers in O(n)!",
                    "fun subarraysWithKDistinct(nums: IntArray, k: Int): Int =\n    atMost(nums, k) - atMost(nums, k - 1)",
                    "Guard `atMost(nums, k)` with `if (k < 0) return 0` so `k == 0` doesn't underflow."
                ),
                lesson(
                    "ch_09_l4", "ch_09", 4, "Minimum Window Substring Template",
                    "Track satisfied requirements with `formed == required`.", 18, "O(n + m)", "O(charset)", "Need/Have Counter",
                    "Count target character needs. Expand right until all required counts are met (`formed == required`), then shrink left as tightly as possible while recording minimum span.",
                    "This single template solves Minimum Window Substring and Anagram Substring Search cleanly.",
                    "// While formed == required:\n//   update bestLen / bestStart\n//   remove s[l]; if count drops below need[c], formed--\n//   l++",
                    "Compare integer counts cleanly (`have[c] == need[c]`) only for characters where `need[c] > 0`."
                ),
                lesson(
                    "ch_09_l5", "ch_09", 5, "Multi-Pointer Convergence (3Sum & 4Sum)",
                    "Fix outer elements and converge inner pointers with deduping.", 15, "O(n^2) / O(n^3)", "O(1) aux", "Sort + Converge",
                    "Sort the array so outer loops fix `i` (and `j` for 4Sum), reducing the inner search to O(n) two-sum convergence.",
                    "Skip duplicate values after finding a valid tuple (`while (l < r && nums[l] == nums[l-1]) l++`) and on outer loops.",
                    "// 3Sum inner loop:\n// val s = nums[i] + nums[l] + nums[r]\n// if (s == 0) { record; l++; r--; skip dupes }",
                    "Use `Long` for 4Sum additions (`nums[i].toLong() + ...`) because 4 ints up to 10^9 overflow 32-bit Int."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_09_1", "How do you count subarrays with EXACTLY K distinct integers in O(n) using sliding window?", listOf("Sort the array", "Compute atMost(K) - atMost(K - 1)", "Use binary search", "Use a min-heap"), 1, "Every valid window of at most K distinct items contributes (r - l + 1) ending subarrays; subtracting atMost(K-1) leaves exact K."),
                QuizQuestion("q_09_2", "In Longest Substring Without Repeating Characters, why check `last[c] >= l`?", listOf("To prevent moving left pointer backward to an older occurrence", "To sort characters", "To count uppercase only", "To handle empty strings"), 0, "A character seen before `l` is outside the current window and should not pull `l` backward."),
                QuizQuestion("q_09_3", "In Maximum Points from k Cards taken from either end, what is the equivalent sliding window?", listOf("Maximum subarray of size k", "Minimum contiguous subarray of size n - k", "Longest palindrome", "Median subarray"), 1, "Total sum is fixed, so maximizing k outer cards minimizes the remaining n - k middle cards."),
            ),
        ),
    )
}
