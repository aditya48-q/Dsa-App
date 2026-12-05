package com.example.data

import com.example.model.ChapterDef
import com.example.model.LearningPhase
import com.example.model.QuizQuestion

internal object DsaCurriculumPart2 {
    val chapters: List<ChapterDef> = listOf(
        ChapterDef(
            id = "ch_10",
            number = 10,
            phase = LearningPhase.PHASE_3,
            title = "Heaps and Priority Queues",
            subtitle = "Binary heaps, Top-K selection, K-way merges, and dual-heap streaming medians",
            prerequisites = listOf("ch_06"),
            lessons = listOf(
                lesson(
                    "ch_10_l1", "ch_10", 1, "Binary Heap Structure & Heapify",
                    "Represent complete binary trees compactly in an array.", 13, "O(log n) push/pop", "O(n)", "Implicit Tree Array",
                    "In a 0-indexed binary heap, parent is `(i-1)/2`, left child `2i+1`, right child `2i+2`. Building a heap bottom-up via sift-down takes O(n), not O(n log n).",
                    "In Kotlin use `java.util.PriorityQueue<T>()` (min-heap by default) or `PriorityQueue<Int>(compareByDescending { it })` for max-heap.",
                    "val minHeap = java.util.PriorityQueue<Int>()\nval maxHeap = java.util.PriorityQueue<Int>(compareByDescending { it })",
                    "Never use `b - a` as a comparator on arbitrary Ints—it overflows on large negatives! Use `b.compareTo(a)`."
                ),
                lesson(
                    "ch_10_l2", "ch_10", 2, "Top-K Pattern (Kth Largest & Frequent Elements)",
                    "Keep a bounded size-k min-heap to track the k largest items.", 14, "O(n log k)", "O(k)", "Bounded Min-Heap",
                    "To find the Kth largest element, maintain a MIN-heap of size k: whenever size exceeds k, evict the smallest. The root is always the Kth largest!",
                    "This avoids sorting all n items and handles infinite streams effortlessly.",
                    "fun findKthLargest(nums: IntArray, k: Int): Int {\n    val pq = java.util.PriorityQueue<Int>()\n    for (v in nums) { pq.add(v); if (pq.size > k) pq.poll() }\n    return pq.peek()!!\n}",
                    "Use a MIN-heap for K largest and a MAX-heap for K smallest—flipping them is the #1 heap mistake."
                ),
                lesson(
                    "ch_10_l3", "ch_10", 3, "K-Way Merge Pattern",
                    "Merge k sorted lists or streams in O(N log k).", 14, "O(N log k)", "O(k)", "Frontier Heap",
                    "Seed a min-heap with the head of each of the k sorted lists. Pop the global minimum and push its `next` node.",
                    "Heap size never exceeds k, turning an O(N * k) scan into O(N log k).",
                    "// Push heads of all non-empty lists into minHeap ordered by node.val\n// While heap not empty: pop min, append to tail, push min.next if non-null",
                    "Guard against empty lists inside the input array before calling `pq.add(head)`."
                ),
                lesson(
                    "ch_10_l4", "ch_10", 4, "Two-Heap Running Median",
                    "Balance a max-heap lower half against a min-heap upper half.", 16, "O(log n) add, O(1) median", "O(n)", "Balanced Dual Heaps",
                    "Keep `low` (max-heap) holding the smaller half and `high` (min-heap) holding the larger half, maintaining `low.size == high.size` or `low.size == high.size + 1`.",
                    "Add to `low`, move `low.poll()` to `high`, and rebalance if `high.size > low.size`. Median is `low.peek()` or average of both tops.",
                    "fun addNum(num: Int, low: java.util.PriorityQueue<Int>, high: java.util.PriorityQueue<Int>) {\n    low.add(num); high.add(low.poll()!!)\n    if (high.size > low.size) low.add(high.poll()!!)\n}",
                    "Use `2.0` (Double) when averaging the two heap peaks to avoid integer truncation."
                ),
                lesson(
                    "ch_10_l5", "ch_10", 5, "Task Scheduling & Cooldown Queues",
                    "Greedily execute highest-frequency available tasks with a heap.", 15, "O(n log 26)", "O(1)", "Max-Heap + Cooldown",
                    "Pop the most frequent ready task from a max-heap, decrement its count, and place it into a cooldown queue stamped with `readyTime = t + n + 1`.",
                    "For pure Task Scheduler minimum time, a closed-form formula `max(tasks.size, (maxFreq - 1) * (n + 1) + maxCount)` also runs in O(n).",
                    "// Formula insight: frame width = (n + 1), full frames = maxFreq - 1",
                    "When simulating with a cooldown queue, jump time forward if the heap is empty and tasks are waiting in cooldown."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_10_1", "Which heap type finds the Kth LARGEST element in O(n log k) time and O(k) space?", listOf("Max-Heap of size k", "Min-Heap of size k", "Max-Heap of size n", "Sorted Linked List"), 1, "A min-heap of size k evicts smaller values, keeping the k largest with the Kth largest at the root."),
                QuizQuestion("q_10_2", "What is the time complexity of building a binary heap bottom-up from an unsorted array of n items?", listOf("O(n log n)", "O(n)", "O(log n)", "O(n^2)"), 1, "Most nodes are near the leaves with small sift-down heights, summing geometrically to O(n)."),
                QuizQuestion("q_10_3", "In Two-Heap Median Finder, which heap stores the smaller half of elements?", listOf("Min-Heap", "Max-Heap", "FIFO Queue", "Stack"), 1, "A Max-Heap on the lower half exposes the largest element of the smaller half in O(1)."),
            ),
        ),
        ChapterDef(
            id = "ch_11",
            number = 11,
            phase = LearningPhase.PHASE_3,
            title = "Greedy Algorithms",
            subtitle = "Greedy choice proofs, interval scheduling, reachability, and exchange arguments",
            prerequisites = listOf("ch_06", "ch_10"),
            lessons = listOf(
                lesson(
                    "ch_11_l1", "ch_11", 1, "Greedy Choice Property & Sorting Proofs",
                    "Know when locally optimal choices guarantee global optimality.", 12, "O(n log n)", "O(1)", "Exchange Argument",
                    "Greedy works when an exchange argument proves any optimal solution can be transformed into the greedy choice without worsening the objective.",
                    "Assign Cookies sorts both children and cookies and matches the smallest sufficient cookie to each child.",
                    "fun findContentChildren(g: IntArray, s: IntArray): Int {\n    g.sort(); s.sort()\n    var i = 0; var j = 0\n    while (i < g.size && j < s.size) { if (s[j] >= g[i]) i++; j++ }\n    return i\n}",
                    "Always test a small counterexample (like coins [1, 3, 4] for target 6) to verify greedy doesn't fail where DP is needed!"
                ),
                lesson(
                    "ch_11_l2", "ch_11", 2, "Interval Scheduling & Non-Overlapping Intervals",
                    "Sort by earliest end time to maximize compatible intervals.", 15, "O(n log n)", "O(1)", "Earliest End First",
                    "Finishing the current interval as early as possible leaves the maximum remaining timeline for future intervals.",
                    "Sort intervals by `end`. Keep an interval whenever `start >= lastEnd`; otherwise increment removals.",
                    "fun eraseOverlapIntervals(intervals: Array<IntArray>): Int {\n    intervals.sortBy { it[1] }\n    var end = Int.MIN_VALUE; var kept = 0\n    for (iv in intervals) if (iv[0] >= end) { kept++; end = iv[1] }\n    return intervals.size - kept\n}",
                    "Sorting by start time works for Merging Intervals, while sorting by END time works for Maximum Non-Overlapping Intervals."
                ),
                lesson(
                    "ch_11_l3", "ch_11", 3, "Jump Games & Farthest Reachable Window",
                    "Track the farthest reachable index in O(n) without DP.", 14, "O(n)", "O(1)", "Reach Frontier",
                    "In Jump Game I, maintain `farthest = max(farthest, i + nums[i])`. If `i > farthest`, index `i` is unreachable.",
                    "In Jump Game II (min jumps), treat each jump as a BFS level `[curEnd..farthest]`: increment `jumps` whenever `i == curEnd`.",
                    "fun minJumps(nums: IntArray): Int {\n    var jumps = 0; var curEnd = 0; var far = 0\n    for (i in 0 until nums.lastIndex) {\n        far = maxOf(far, i + nums[i])\n        if (i == curEnd) { jumps++; curEnd = far }\n    }\n    return jumps\n}",
                    "Stop the Jump Game II loop at `nums.lastIndex - 1` so you do not count an extra jump after already reaching the last index."
                ),
                lesson(
                    "ch_11_l4", "ch_11", 4, "Two-Pass Greedy (Candy Distribution)",
                    "Satisfy left-neighbor and right-neighbor constraints separately.", 14, "O(n)", "O(n)", "Left-Right Passes",
                    "When constraints depend on both neighbors, run a left-to-right pass enforcing `a[i] > a[i-1]` and a right-to-left pass taking `max` to preserve both directions.",
                    "Candy distributes `candies[i] = max(candies[i], candies[i+1] + 1)` on the backward pass.",
                    "fun candy(r: IntArray): Int {\n    val c = IntArray(r.size) { 1 }\n    for (i in 1 until r.size) if (r[i] > r[i - 1]) c[i] = c[i - 1] + 1\n    for (i in r.lastIndex - 1 downTo 0) if (r[i] > r[i + 1]) c[i] = maxOf(c[i], c[i + 1] + 1)\n    return c.sum()\n}",
                    "Never overwrite `c[i]` directly on the second pass—always take `maxOf` so you don't break the left-neighbor constraint."
                ),
                lesson(
                    "ch_11_l5", "ch_11", 5, "Range Tracking (Valid Parenthesis String)",
                    "Maintain feasible min/max open count bounds.", 13, "O(n)", "O(1)", "Min-Max Interval",
                    "Wildcards `*` can be `(`, `)`, or empty. Track `[low, high]` possible open parentheses count at each character.",
                    "Clamp `low = max(0, low)` since negative opens are invalid; if `high < 0`, return false immediately. Valid at end iff `low == 0`.",
                    "fun checkValidString(s: String): Boolean {\n    var lo = 0; var hi = 0\n    for (c in s) {\n        lo += if (c == '(') 1 else -1\n        hi += if (c == ')') -1 else 1\n        if (hi < 0) return false\n        if (lo < 0) lo = 0\n    }\n    return lo == 0\n}",
                    "Do not clamp `hi` to 0—if `hi < 0` there are strictly too many closing parens and recovery is impossible."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_11_1", "How should intervals be sorted to find the maximum number of non-overlapping intervals?", listOf("By start time ascending", "By end time ascending", "By duration descending", "By start time descending"), 1, "Picking the interval that finishes earliest maximizes remaining time for subsequent intervals."),
                QuizQuestion("q_11_2", "In Jump Game II, how does the O(n) greedy solution find minimum jumps?", listOf("Dynamic programming table", "Expands farthest reach per jump boundary like implicit BFS levels", "Tries longest jump from index 0 only", "Uses a priority queue"), 1, "Tracking curEnd and farthest simulates BFS layers in O(n) time and O(1) space."),
                QuizQuestion("q_11_3", "Why does Candy take `maxOf(c[i], c[i+1] + 1)` on the right-to-left pass?", listOf("To save memory", "To satisfy right-neighbor rating without violating the left-neighbor pass", "To avoid negative numbers", "To handle equal ratings"), 1, "Using maxOf preserves the larger requirement from both directional scans."),
            ),
        ),
        ChapterDef(
            id = "ch_12",
            number = 12,
            phase = LearningPhase.PHASE_3,
            title = "Binary Trees",
            subtitle = "DFS/BFS traversals, diameter, path sums, LCA, and tree serialization",
            prerequisites = listOf("ch_03", "ch_08"),
            lessons = listOf(
                lesson(
                    "ch_12_l1", "ch_12", 1, "DFS Traversals (Preorder, Inorder, Postorder)",
                    "Master recursive and iterative stack-based tree traversals.", 14, "O(n)", "O(h)", "DFS Orderings",
                    "Preorder (Root-L-R) clones/serializes trees, Inorder (L-Root-R) yields sorted order on BSTs, and Postorder (L-R-Root) computes bottom-up subtree metrics.",
                    "Iterative Inorder pushes all left children onto a stack, visits top, then moves to `node.right`.",
                    "fun inorder(root: TreeNode?): List<Int> {\n    val res = mutableListOf<Int>(); val st = ArrayDeque<TreeNode>()\n    var cur = root\n    while (cur != null || st.isNotEmpty()) {\n        while (cur != null) { st.addLast(cur); cur = cur.left }\n        cur = st.removeLast(); res.add(cur.`val`); cur = cur.right\n    }\n    return res\n}",
                    "Remember tree height `h` is O(log n) for balanced trees and O(n) for skewed trees."
                ),
                lesson(
                    "ch_12_l2", "ch_12", 2, "BFS Level Order, Zigzag & Side Views",
                    "Snapshot queue size per level to process trees layer by layer.", 14, "O(n)", "O(w)", "Level-Size Loop",
                    "Capture `val size = q.size` at the start of each iteration to group nodes by exact depth.",
                    "Right Side View simply records the last node (`i == size - 1`) of every BFS level.",
                    "fun levelOrder(root: TreeNode?): List<List<Int>> {\n    if (root == null) return emptyList()\n    val res = mutableListOf<List<Int>>(); val q = ArrayDeque<TreeNode>()\n    q.addLast(root)\n    while (q.isNotEmpty()) {\n        val lvl = mutableListOf<Int>()\n        repeat(q.size) {\n            val n = q.removeFirst(); lvl.add(n.`val`)\n            n.left?.let(q::addLast); n.right?.let(q::addLast)\n        }\n        res.add(lvl)\n    }\n    return res\n}",
                    "Do not call `q.size` dynamically inside a `while` condition without snapshotting it first."
                ),
                lesson(
                    "ch_12_l3", "ch_12", 3, "Height, Balanced Tree, Diameter & Max Path Sum",
                    "Compute global answers while returning single-branch values upward.", 16, "O(n)", "O(h)", "Bottom-Up Postorder",
                    "Diameter and Max Path Sum update a global `best` combining left + right branches at each node, while returning only ONE branch (`node + max(L, R)`) to the parent.",
                    "For Max Path Sum, clamp negative child contributions with `maxOf(0, dfs(child))`.",
                    "var best = Int.MIN_VALUE\nfun maxGain(n: TreeNode?): Int {\n    if (n == null) return 0\n    val l = maxOf(0, maxGain(n.left))\n    val r = maxOf(0, maxGain(n.right))\n    best = maxOf(best, n.`val` + l + r)\n    return n.`val` + maxOf(l, r)\n}",
                    "Returning `n.val + l + r` to the parent is invalid because a path cannot fork at an ancestor and still continue upward."
                ),
                lesson(
                    "ch_12_l4", "ch_12", 4, "Lowest Common Ancestor & Distance K",
                    "Bubble up matching targets and convert trees to undirected graphs.", 16, "O(n)", "O(h) / O(n)", "Ancestor Bubbling",
                    "In LCA, if `root == p || root == q` return `root`. If both left and right recursive calls return non-null, `root` is the LCA!",
                    "For All Nodes Distance K, build a `parent` map with one DFS, then run BFS radially outward using `left`, `right`, and `parent[node]`.",
                    "fun lca(root: TreeNode?, p: TreeNode, q: TreeNode): TreeNode? {\n    if (root == null || root == p || root == q) return root\n    val l = lca(root.left, p, q); val r = lca(root.right, p, q)\n    return if (l != null && r != null) root else l ?: r\n}",
                    "In Distance K BFS, maintain a `visited` set so upward/downward edges don't bounce infinitely."
                ),
                lesson(
                    "ch_12_l5", "ch_12", 5, "Reconstruction & Serialization",
                    "Rebuild unique trees from Preorder+Inorder and encode null markers.", 16, "O(n)", "O(n)", "Index Map Split",
                    "Preorder's first element is always the root; look up its index in Inorder via a HashMap to split left and right subtrees in O(1).",
                    "Serialization records `#` for null pointers in preorder/level-order so deserialization reconstructs exact topology unambiguously.",
                    "// HashMap<Int, Int> maps inorder value -> index for O(1) root lookup\n// leftSize = rootIdx - inLeft",
                    "Standard Preorder + Inorder reconstruction assumes unique node values."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_12_1", "In Binary Tree Maximum Path Sum, what must the DFS helper return to its parent?", listOf("Left + Right + Node", "Node + max(0, Left, Right)", "Global max so far", "Tree height"), 1, "A valid path extending into a parent can only choose at most one downward child branch."),
                QuizQuestion("q_12_2", "Why do we store Inorder indices in a HashMap when reconstructing from Preorder + Inorder?", listOf("To handle duplicate values", "To find the root split in O(1), keeping total time O(n) instead of O(n^2)", "To avoid recursion", "To sort values"), 1, "Linearly scanning Inorder at every node degrades skewed trees to O(n^2)."),
                QuizQuestion("q_12_3", "In Lowest Common Ancestor, what does it mean when both `lca(left)` and `lca(right)` return non-null?", listOf("p and q are identical", "p and q lie in different subtrees, so current root is the LCA", "The tree is invalid", "Neither target exists"), 1, "When one target is found left and one right, the current node is their deepest common ancestor."),
            ),
        ),
        ChapterDef(
            id = "ch_13",
            number = 13,
            phase = LearningPhase.PHASE_3,
            title = "Binary Search Trees",
            subtitle = "BST invariants, bounded validation, deletion, iterators, and recovery",
            prerequisites = listOf("ch_12"),
            lessons = listOf(
                lesson(
                    "ch_13_l1", "ch_13", 1, "BST Search, Insert & Delete",
                    "Leverage ordering to descend a single root-to-leaf path.", 15, "O(h)", "O(1) / O(h)", "Ordered Descent",
                    "Every node in the left subtree is strictly `< root.val` and every node in the right subtree is strictly `> root.val`.",
                    "When deleting a node with two children, replace its value with its inorder successor (minimum in right subtree) and recursively delete that successor.",
                    "fun deleteNode(root: TreeNode?, key: Int): TreeNode? {\n    if (root == null) return null\n    when {\n        key < root.`val` -> root.left = deleteNode(root.left, key)\n        key > root.`val` -> root.right = deleteNode(root.right, key)\n        else -> {\n            if (root.left == null) return root.right\n            if (root.right == null) return root.left\n            var succ = root.right!!\n            while (succ.left != null) succ = succ.left!!\n            root.`val` = succ.`val`\n            root.right = deleteNode(root.right, succ.`val`)\n        }\n    }\n    return root\n}",
                    "Do not forget to reassign `root.left = ...` and `root.right = ...` after recursive calls."
                ),
                lesson(
                    "ch_13_l2", "ch_13", 2, "Validate BST with Min/Max Bounds",
                    "Propagate strict `(min, max)` ranges down every subtree.", 13, "O(n)", "O(h)", "Range Invariant",
                    "Checking only `left.val < root.val < right.val` is WRONG! A node deep inside the right subtree could still be smaller than an ancestor.",
                    "Pass `Long.MIN_VALUE` and `Long.MAX_VALUE` bounds down so `Int.MIN_VALUE` / `Int.MAX_VALUE` node values validate cleanly.",
                    "fun isValidBst(n: TreeNode?, lo: Long = Long.MIN_VALUE, hi: Long = Long.MAX_VALUE): Boolean =\n    if (n == null) true\n    else n.`val` > lo && n.`val` < hi && isValidBst(n.left, lo, n.`val`.toLong()) && isValidBst(n.right, n.`val`.toLong(), hi)",
                    "Using `Int.MIN_VALUE` as the initial bound breaks when a valid BST contains a node with value `-2147483648`."
                ),
                lesson(
                    "ch_13_l3", "ch_13", 3, "Kth Smallest, BST Iterator & LCA in BST",
                    "Exploit sorted inorder order and O(h) split point for LCA.", 14, "O(h + k) / O(h)", "O(h)", "Controlled Inorder",
                    "BST Iterator maintains a stack of left-spine nodes, achieving O(1) amortized `next()` and O(h) memory.",
                    "LCA in a BST does not need full traversal: move left if both `p, q < root`, move right if both `> root`, else `root` is the split point.",
                    "fun lcaBst(root: TreeNode?, p: Int, q: Int): TreeNode? {\n    var cur = root\n    while (cur != null) {\n        cur = when {\n            p < cur.`val` && q < cur.`val` -> cur.left\n            p > cur.`val` && q > cur.`val` -> cur.right\n            else -> return cur\n        }\n    }\n    return null\n}",
                    "Two Sum IV in a BST can pair a forward BST Iterator with a reverse BST Iterator for O(n) time and O(h) space!"
                ),
                lesson(
                    "ch_13_l4", "ch_13", 4, "BST Construction from Preorder & Recovery",
                    "Build BSTs in O(n) via upper bounds and repair two swapped nodes.", 15, "O(n)", "O(h)", "Bound Construction",
                    "Constructing a BST from Preorder takes an upper bound `bound`: consume `preorder[idx]` while `< bound`, recursing left with `val` and right with `bound`.",
                    "In Recover BST, an inorder traversal detects 1 or 2 inversions (`prev.val > cur.val`); swap the first violation's `prev` with the last violation's `cur`.",
                    "// Recover BST inversion detection:\n// if (prev != null && prev.val > cur.val) {\n//   if (first == null) first = prev\n//   second = cur\n// }",
                    "Swapped nodes may be adjacent in inorder (1 inversion) or separated (2 inversions)—updating `second = cur` handles both cases cleanly."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_13_1", "Why is checking only `node.left.val < node.val < node.right.val` insufficient to validate a BST?", listOf("It is O(n^2)", "A descendant can violate an ancestor's bound even while satisfying its immediate parent", "BSTs allow equal keys", "It misses leaf nodes"), 1, "Every node in the entire left subtree must be less than the ancestor, requiring propagated (min, max) bounds."),
                QuizQuestion("q_13_2", "What is the space complexity of a controlled-stack BST Iterator?", listOf("O(1)", "O(h)", "O(n)", "O(n log n)"), 1, "Only the current left-spine path of at most h nodes resides on the stack."),
                QuizQuestion("q_13_3", "When deleting a BST node with two children, what replaces its value?", listOf("Its left child always", "Its inorder successor (min of right subtree) or inorder predecessor", "The tree root", "0"), 1, "The inorder successor is strictly greater than the left subtree and smaller than the rest of the right subtree."),
            ),
        ),
        ChapterDef(
            id = "ch_14",
            number = 14,
            phase = LearningPhase.PHASE_3,
            title = "Graphs Foundations & Traversals",
            subtitle = "Adjacency lists, multi-source BFS, DFS components, cycles & bipartiteness",
            prerequisites = listOf("ch_08", "ch_12"),
            lessons = listOf(
                lesson(
                    "ch_14_l1", "ch_14", 1, "Graph Representations & Connected Components",
                    "Choose adjacency lists vs matrices and count components.", 13, "O(V + E)", "O(V + E)", "Adjacency List",
                    "Sparse graphs (most interview problems) belong in adjacency lists `Array(n) { mutableListOf<Int>() }` using O(V + E) memory rather than O(V^2) matrices.",
                    "Outer loop over `0 until n` launching DFS/BFS on unvisited vertices visits every disconnected component.",
                    "val adj = Array(n) { mutableListOf<Int>() }\nfor ((u, v) in edges) { adj[u].add(v); adj[v].add(u) }",
                    "Always mark nodes visited BEFORE pushing onto the BFS queue, never on pop, to prevent exponential duplicate enqueues."
                ),
                lesson(
                    "ch_14_l2", "ch_14", 2, "Multi-Source BFS & Unweighted Shortest Paths",
                    "Expand waves simultaneously from all starting sources.", 16, "O(V + E)", "O(V)", "Multi-Source Wave",
                    "BFS guarantees the shortest path in unweighted graphs because it visits vertices in strictly non-decreasing distance order.",
                    "In Rotting Oranges and 01 Matrix, enqueue ALL initial sources (rotten oranges or 0-cells) at distance 0 before starting the BFS loop.",
                    "val q = ArrayDeque<Pair<Int, Int>>()\nfor (r in 0 until m) for (c in 0 until n) if (grid[r][c] == 2) q.addLast(r to c)\n// Expand level by level in 4 directions",
                    "For Word Ladder, track level depth and remove words from the dictionary set as soon as they are enqueued."
                ),
                lesson(
                    "ch_14_l3", "ch_14", 3, "Grid DFS & Boundary Flood Fill",
                    "Solve Surrounded Regions and Number of Enclaves from borders inward.", 14, "O(m * n)", "O(m * n)", "Border-Inward Flood",
                    "Instead of testing whether every interior region touches the border, start DFS/BFS from border cells and mark all border-connected cells safe.",
                    "Every remaining unmarked interior cell is guaranteed surrounded or enclaved!",
                    "val dirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)\nfun flood(r: Int, c: Int, grid: Array<CharArray>) {\n    if (r !in grid.indices || c !in grid[0].indices || grid[r][c] != 'O') return\n    grid[r][c] = '#'\n    for ((dr, dc) in dirs) flood(r + dr, c + dc, grid)\n}",
                    "Check bounds before indexing `grid[r][c]` and guard against infinite recursion if replacement color equals original color."
                ),
                lesson(
                    "ch_14_l4", "ch_14", 4, "Cycle Detection (Undirected vs Directed)",
                    "Use parent tracking for undirected and 3-color states for directed.", 16, "O(V + E)", "O(V)", "3-Color DFS",
                    "Undirected graphs have a cycle iff a visited neighbor is not the immediate parent. Directed graphs need 3 states: 0=unvisited, 1=visiting (on current recursion path), 2=done.",
                    "A directed back-edge exists ONLY when reaching a node in state 1 (`visiting`), NOT state 2 (cross-edge).",
                    "// Directed cycle check:\n// state[u] = 1\n// for (v in adj[u]) if (state[v] == 1 || (state[v] == 0 && hasCycle(v))) return true\n// state[u] = 2; return false",
                    "Using a single boolean `visited` array on directed graphs falsely reports cycles on DAG diamonds (`A->B, A->C, B->D, C->D`)."
                ),
                lesson(
                    "ch_14_l5", "ch_14", 5, "Bipartite Graph 2-Coloring",
                    "Partition vertices into two conflict-free groups with BFS/DFS.", 13, "O(V + E)", "O(V)", "2-Coloring",
                    "A graph is bipartite iff it contains no odd-length cycle, which holds iff every edge connects opposite colors (0 and 1).",
                    "Run BFS/DFS from every uncolored vertex, coloring neighbors `1 - color[u]`; any neighbor already matching `color[u]` disproves bipartiteness.",
                    "val color = IntArray(n) { -1 }\n// If color[v] == -1 -> color[v] = 1 - color[u]; enqueue(v)\n// Else if color[v] == color[u] -> return false",
                    "Do not assume the graph is connected—loop over all `0 until n` so disconnected odd cycles are caught."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_14_1", "Why should nodes be marked visited when ENQUEUING in BFS rather than when dequeuing?", listOf("Faster hash function", "Prevents the same node from being pushed multiple times by peers in the same layer", "Required by Kotlin ArrayDeque", "Makes BFS O(log V)"), 1, "Marking on pop allows multiple parents in the same layer to enqueue the same child repeatedly."),
                QuizQuestion("q_14_2", "Why does directed cycle detection require 3 states (unvisited, visiting, done) instead of 2?", listOf("To count edge weights", "To distinguish true back-edges on the active path from safe cross-edges to finished subtrees", "Because graphs can have self-loops only", "To support negative nodes"), 1, "A DAG diamond reaches a finished node twice without forming any cycle."),
                QuizQuestion("q_14_3", "A graph is bipartite if and only if it contains no:", listOf("Even-length cycles", "Odd-length cycles", "Self-edges only", "Connected components"), 1, "Any odd cycle forces two adjacent vertices to share the same color."),
            ),
        ),
        ChapterDef(
            id = "ch_15",
            number = 15,
            phase = LearningPhase.PHASE_4,
            title = "Shortest Paths, Topo Sort & MST",
            subtitle = "Kahn's topological sort, Dijkstra, Bellman-Ford, Disjoint Set Union & Tarjan bridges",
            prerequisites = listOf("ch_10", "ch_14"),
            lessons = listOf(
                lesson(
                    "ch_15_l1", "ch_15", 1, "Topological Sort (Kahn's BFS & DFS)",
                    "Order DAG dependencies and detect cycles via in-degrees.", 15, "O(V + E)", "O(V + E)", "In-Degree Queue",
                    "Kahn's algorithm enqueues all vertices with `indegree == 0`. Popping a vertex decrements its neighbors' in-degrees, enqueuing any that reach 0.",
                    "If the produced order contains fewer than V vertices, the directed graph contains a cycle (Course Schedule I & II).",
                    "val q = ArrayDeque<Int>()\nfor (i in 0 until n) if (indeg[i] == 0) q.addLast(i)\nwhile (q.isNotEmpty()) {\n    val u = q.removeFirst(); order.add(u)\n    for (v in adj[u]) if (--indeg[v] == 0) q.addLast(v)\n}",
                    "Check edge direction carefully in Course Schedule: `[a, b]` means `b -> a` (b before a)."
                ),
                lesson(
                    "ch_15_l2", "ch_15", 2, "Dijkstra's Shortest Path Algorithm",
                    "Compute single-source shortest paths with non-negative weights.", 18, "O((V + E) log V)", "O(V + E)", "Min-Heap Relaxation",
                    "Greedily finalize the closest unsettled vertex from a min-heap `(dist, u)` and relax outgoing edges `if (d + w < dist[v])`.",
                    "Skip stale heap entries immediately with `if (d > dist[u]) continue`.",
                    "val pq = java.util.PriorityQueue<Pair<Int, Int>>(compareBy { it.first })\ndist[src] = 0; pq.add(0 to src)\nwhile (pq.isNotEmpty()) {\n    val (d, u) = pq.poll()!!\n    if (d > dist[u]) continue\n    for ((v, w) in adj[u]) if (d + w < dist[v]) {\n        dist[v] = d + w; pq.add(dist[v] to v)\n    }\n}",
                    "Dijkstra FAILS with negative edge weights! Use Bellman-Ford when negative weights exist."
                ),
                lesson(
                    "ch_15_l3", "ch_15", 3, "Bellman-Ford, K-Stops & Floyd-Warshall",
                    "Handle negative edges, hop constraints, and all-pairs shortest paths.", 16, "O(VE) / O(V^3)", "O(V) / O(V^2)", "Edge Relaxation",
                    "Bellman-Ford relaxes all edges V-1 times. For Cheapest Flights Within K Stops, copy `prevDist` each round for `k + 1` rounds so paths cannot use extra edges in one iteration.",
                    "Floyd-Warshall tries every intermediate pivot `k` in the OUTERMOST loop: `dist[i][j] = min(dist[i][j], dist[i][k] + dist[k][j])`.",
                    "for (k in 0 until n)\n  for (i in 0 until n)\n    for (j in 0 until n)\n      if (d[i][k] + d[k][j] < d[i][j]) d[i][j] = d[i][k] + d[k][j]",
                    "In Floyd-Warshall, putting `k` in the innermost loop produces completely wrong shortest paths."
                ),
                lesson(
                    "ch_15_l4", "ch_15", 4, "Disjoint Set Union (Union-Find)",
                    "Merge dynamic components in near-O(1) amortized time.", 16, "O(alpha(N))", "O(N)", "Path Compression + Rank",
                    "DSU maintains disjoint sets with `find(x)` (path compression) and `union(a, b)` (union by size or rank), achieving inverse Ackermann O(alpha(N)) time.",
                    "Powers Accounts Merge, Number of Operations to Make Network Connected, Making A Large Island, and Kruskal's MST.",
                    "class DSU(n: Int) {\n    private val p = IntArray(n) { it }\n    private val sz = IntArray(n) { 1 }\n    fun find(x: Int): Int = if (p[x] == x) x else find(p[x]).also { p[x] = it }\n    fun union(a: Int, b: Int): Boolean {\n        var ra = find(a); var rb = find(b)\n        if (ra == rb) return false\n        if (sz[ra] < sz[rb]) { val t = ra; ra = rb; rb = t }\n        p[rb] = ra; sz[ra] += sz[rb]; return true\n    }\n}",
                    "Always call `find(x)` instead of reading `p[x]` directly when checking component membership."
                ),
                lesson(
                    "ch_15_l5", "ch_15", 5, "Minimum Spanning Trees & Tarjan's Bridges",
                    "Connect all vertices cheaply and find critical cut-edges.", 17, "O(E log E) / O(V+E)", "O(V + E)", "Kruskal & Low-Link",
                    "Kruskal sorts edges by weight and adds an edge whenever `dsu.union(u, v)` succeeds until `V - 1` edges are chosen.",
                    "Tarjan's Bridge algorithm tracks discovery time `tin[u]` and lowest reachable time `low[u]`: edge `(u, v)` is a bridge iff `low[v] > tin[u]`.",
                    "// Tarjan bridge condition on tree edge u -> v:\n// dfs(v, u); low[u] = minOf(low[u], low[v])\n// if (low[v] > tin[u]) bridges.add(listOf(u, v))",
                    "In Tarjan's DFS on undirected graphs, skip the immediate parent edge `v == parent` so you don't treat it as a back-edge."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_15_1", "In Floyd-Warshall, which loop variable MUST be the outermost loop?", listOf("Source i", "Destination j", "Intermediate pivot k", "Order does not matter"), 2, "Iterating intermediate vertex k outermost ensures subpaths through {0..k-1} are finalized first."),
                QuizQuestion("q_15_2", "In Tarjan's algorithm, when is tree edge (u -> v) a bridge?", listOf("low[v] == tin[u]", "low[v] > tin[u]", "low[v] < tin[u]", "tin[v] < tin[u]"), 1, "If v's subtree cannot reach u or any ancestor of u via a back-edge, removing (u,v) disconnects the graph."),
                QuizQuestion("q_15_3", "Why do we check `if (d > dist[u]) continue` when popping from Dijkstra's min-heap?", listOf("To handle negative weights", "To skip outdated heap entries already improved by a shorter path", "To stop after k hops", "To avoid visiting the source"), 1, "Standard binary heaps don't support decrease-key, so stale duplicates are lazily skipped on pop."),
            ),
        ),
        ChapterDef(
            id = "ch_16",
            number = 16,
            phase = LearningPhase.PHASE_4,
            title = "Dynamic Programming Fundamentals",
            subtitle = "Optimal substructure, 1D/2D DP, knapsack subsequences & space optimization",
            prerequisites = listOf("ch_03", "ch_04"),
            lessons = listOf(
                lesson(
                    "ch_16_l1", "ch_16", 1, "Memoization vs Tabulation (1D Linear DP)",
                    "Convert exponential recursion into O(n) cached states.", 15, "O(n)", "O(1)..O(n)", "State + Transition",
                    "DP applies when a problem has overlapping subproblems and optimal substructure. Define `dp[i]` clearly in one sentence before writing code.",
                    "House Robber: `dp[i] = max(dp[i-1], dp[i-2] + nums[i])`. Since `dp[i]` depends only on the last 2 states, compress to O(1) space!",
                    "fun rob(nums: IntArray): Int {\n    var prev2 = 0; var prev1 = 0\n    for (v in nums) {\n        val cur = maxOf(prev1, prev2 + v)\n        prev2 = prev1; prev1 = cur\n    }\n    return prev1\n}",
                    "For circular House Robber II, run linear `rob` twice: on `[0..n-2]` and `[1..n-1]`, taking the max."
                ),
                lesson(
                    "ch_16_l2", "ch_16", 2, "2D Grid Path DP",
                    "Aggregate path counts and minimum costs across matrix cells.", 15, "O(m * n)", "O(n)", "Row Compression",
                    "In Unique Paths / Minimum Path Sum, cell `(r, c)` transitions from `(r-1, c)` and `(r, c-1)`.",
                    "Because each row only reads the previous row and current row's left cell, a single 1D array `dp[cols]` suffices!",
                    "fun minPathSum(g: Array<IntArray>): Int {\n    val dp = IntArray(g[0].size) { Int.MAX_VALUE / 2 }; dp[0] = 0\n    for (r in g.indices) for (c in g[0].indices) {\n        val left = if (c > 0) dp[c - 1] else Int.MAX_VALUE / 2\n        dp[c] = minOf(dp[c], left) + g[r][c]\n    }\n    return dp.last()\n}",
                    "Check obstacles (`grid[r][c] == 1`) FIRST in Unique Paths II—even cell `(0,0)` can be blocked!"
                ),
                lesson(
                    "ch_16_l3", "ch_16", 3, "0/1 Knapsack & Subset Sum",
                    "Decide include vs exclude on each item with backward 1D sweep.", 17, "O(n * target)", "O(target)", "Backward 1D Sweep",
                    "Partition Equal Subset Sum checks if a subset reaches `totalSum / 2`. State `dp[s]` = whether sum `s` is reachable.",
                    "In 1D space-optimized 0/1 knapsack, iterate capacity `s` BACKWARDS (`target downTo num`) so each item is used at most once.",
                    "fun canPartition(nums: IntArray): Boolean {\n    val sum = nums.sum(); if (sum % 2 != 0) return false\n    val target = sum / 2; val dp = BooleanArray(target + 1); dp[0] = true\n    for (num in nums) for (s in target downTo num) if (dp[s - num]) dp[s] = true\n    return dp[target]\n}",
                    "Iterating `s` forwards in 1D turns 0/1 Knapsack into Unbounded Knapsack—reusing the same element multiple times!"
                ),
                lesson(
                    "ch_16_l4", "ch_16", 4, "Unbounded Knapsack (Coin Change I & II)",
                    "Allow unlimited reuse with forward capacity sweeps.", 16, "O(n * amount)", "O(amount)", "Forward 1D Sweep",
                    "Coin Change I minimizes coin count; Coin Change II counts combinations. Iterating `coin` in the outer loop and `a` forwards in the inner loop guarantees combinations (not permutations).",
                    "Initialize min-DP with `amount + 1` sentinel instead of `Int.MAX_VALUE` so `+ 1` never overflows.",
                    "fun coinChange(coins: IntArray, amount: Int): Int {\n    val dp = IntArray(amount + 1) { amount + 1 }; dp[0] = 0\n    for (c in coins) for (a in c..amount) dp[a] = minOf(dp[a], dp[a - c] + 1)\n    return if (dp[amount] > amount) -1 else dp[amount]\n}",
                    "Swapping outer `amount` and inner `coins` counts permutations (1+2 and 2+1 separately) instead of combinations!"
                ),
                lesson(
                    "ch_16_l5", "ch_16", 5, "3D Multi-Agent Grid DP (Cherry Pickup II)",
                    "Synchronize two movers advancing row-by-row together.", 15, "O(R * C^2)", "O(C^2)", "Joint State (r, c1, c2)",
                    "Both robots move down one row simultaneously, so row `r` is shared and state reduces from 4D `(r1,c1,r2,c2)` to 3D `(r, c1, c2)`.",
                    "When `c1 == c2`, collect the cell's cherries only once; try all 9 `(dc1, dc2)` transitions in `{-1, 0, 1}^2`.",
                    "// gain = if (c1 == c2) grid[r][c1] else grid[r][c1] + grid[r][c2]",
                    "Always validate both `c1` and `c2` stay inside `0 until cols`."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_16_1", "In 1D space-optimized 0/1 Knapsack, why must the inner capacity loop iterate BACKWARDS?", listOf("It is faster on CPU cache", "So each item is only used at most once, reading un-updated previous-row states", "To avoid index 0", "To count permutations"), 1, "Going backwards guarantees dp[s - w] still reflects the previous item layer."),
                QuizQuestion("q_16_2", "In Coin Change II (counting combinations), which loop goes on the outside?", listOf("Coins outer, amount inner", "Amount outer, coins inner", "Either order gives combinations", "Reverse amount outer"), 0, "Fixing coins outer ensures coin orders like 1+2 and 2+1 are never double-counted."),
                QuizQuestion("q_16_3", "Why use `amount + 1` instead of `Int.MAX_VALUE` as infinity in Coin Change?", listOf("Saves memory", "Prevents integer overflow when adding + 1 in `dp[a - c] + 1`", "Required by Kotlin", "Handles negative coins"), 1, "Int.MAX_VALUE + 1 wraps to Int.MIN_VALUE and corrupts minOf()."),
            ),
        ),
        ChapterDef(
            id = "ch_17",
            number = 17,
            phase = LearningPhase.PHASE_4,
            title = "Advanced Dynamic Programming",
            subtitle = "String DP (LCS/Edit Distance), Stock state machines, LIS & Partition DP",
            prerequisites = listOf("ch_16"),
            lessons = listOf(
                lesson(
                    "ch_17_l1", "ch_17", 1, "DP on Strings (LCS, Edit Distance & Matching)",
                    "Align two prefixes `(i, j)` with match or edit transitions.", 18, "O(n * m)", "O(m)", "Prefix Alignment",
                    "For LCS: if `s[i-1] == t[j-1]` take `1 + dp[i-1][j-1]`, else `max(dp[i-1][j], dp[i][j-1])`. Longest Palindromic Subsequence is simply `LCS(s, s.reversed())`!",
                    "Edit Distance takes `1 + min(insert, delete, replace)` on mismatch: `dp[i][j-1]`, `dp[i-1][j]`, `dp[i-1][j-1]`.",
                    "fun lcs(a: String, b: String): Int {\n    var prev = IntArray(b.length + 1)\n    for (i in 1..a.length) {\n        val cur = IntArray(b.length + 1)\n        for (j in 1..b.length) cur[j] = if (a[i-1] == b[j-1]) prev[j-1] + 1 else maxOf(prev[j], cur[j-1])\n        prev = cur\n    }\n    return prev[b.length]\n}",
                    "In Wildcard Matching, initialize row 0 carefully for leading `*` characters that match empty string."
                ),
                lesson(
                    "ch_17_l2", "ch_17", 2, "Stock Trading State-Machine DP",
                    "Model hold/cash/cooldown/transaction-limit states uniformly.", 16, "O(n * k)", "O(k)", "Finite State Machine",
                    "Every stock problem reduces to two states per day (and transaction count `t`): `hold` (own a stock) and `cash` (no stock).",
                    "Transitions: `hold = max(hold, prevCash - price)`, `cash = max(cash, prevHold + price - fee)`.",
                    "fun maxProfitCooldown(prices: IntArray): Int {\n    var hold = Int.MIN_VALUE / 2; var sold = 0; var rest = 0\n    for (p in prices) {\n        val prevSold = sold\n        sold = hold + p\n        hold = maxOf(hold, rest - p)\n        rest = maxOf(rest, prevSold)\n    }\n    return maxOf(sold, rest)\n}",
                    "Snapshot previous-day states before updating so you don't buy and sell in a way that violates cooldown."
                ),
                lesson(
                    "ch_17_l3", "ch_17", 3, "Longest Increasing Subsequence (O(n^2) & O(n log n))",
                    "Combine DP or patience-sorting binary search over tails.", 17, "O(n log n)", "O(n)", "Patience Tails",
                    "Maintain `tails[len]` = smallest possible ending value of an increasing subsequence of length `len + 1`.",
                    "For each `x`, binary search lower bound in `tails` and replace it (or append if larger than all tails). `tails.size` equals the exact LIS length!",
                    "fun lengthOfLIS(nums: IntArray): Int {\n    val tails = mutableListOf<Int>()\n    for (x in nums) {\n        var lo = 0; var hi = tails.size\n        while (lo < hi) { val m = (lo + hi) / 2; if (tails[m] < x) lo = m + 1 else hi = m }\n        if (lo == tails.size) tails.add(x) else tails[lo] = x\n    }\n    return tails.size\n}",
                    "Note that `tails` stores the optimal LENGTH, not necessarily a valid subsequence itself!"
                ),
                lesson(
                    "ch_17_l4", "ch_17", 4, "Partition & Interval DP (Burst Balloons, Stick Cuts)",
                    "Choose the LAST action inside interval `[l..r]` to decouple subproblems.", 20, "O(n^3)", "O(n^2)", "Interval Split",
                    "In Burst Balloons, picking the FIRST balloon to burst couples left and right neighbors. Picking the LAST balloon `k` to burst inside `(l, r)` keeps boundaries fixed at `nums[l]` and `nums[r]`!",
                    "Iterate interval length `len` from smallest to largest so smaller intervals are ready before larger ones.",
                    "// Burst Balloons transition:\n// dp[l][r] = max over k in (l+1 until r) of:\n//   dp[l][k] + dp[k][r] + a[l] * a[k] * a[r]",
                    "Pad input with sentinel 1s at both ends for Burst Balloons, and pad stick cuts with `0` and `n` then sort!"
                ),
                lesson(
                    "ch_17_l5", "ch_17", 5, "Count Square Submatrices & 2D DP Extensions",
                    "Compute largest square ending at `(r, c)` from 3 neighbors.", 13, "O(m * n)", "O(n)", "Min-of-3 Square",
                    "A cell with `1` forms a square of side `1 + min(top, left, topLeft)`. Summing `dp[r][c]` across all cells counts every all-ones square submatrix.",
                    "This exact recurrence also solves Maximal Square and generalizes to DP on rectangles.",
                    "// if (matrix[r][c] == 1)\n//   dp[r][c] = 1 + minOf(dp[r-1][c], dp[r][c-1], dp[r-1][c-1])",
                    "Handle row 0 and col 0 cleanly so `r - 1` and `c - 1` stay in bounds."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_17_1", "How can Longest Palindromic Subsequence of `s` be computed using LCS?", listOf("LCS(s, s)", "LCS(s, s.reversed())", "LCS(s, sorted(s))", "Cannot use LCS"), 1, "A palindrome reads identically forwards and backwards, so common subsequences with its reverse are palindromes."),
                QuizQuestion("q_17_2", "In Burst Balloons, why do we choose the LAST balloon to burst in interval (l, r)?", listOf("It avoids sorting", "So left and right subproblems remain independent with fixed boundaries l and r", "It runs in O(n)", "It removes recursion"), 1, "When k bursts last, everything inside (l, k) and (k, r) is already gone, leaving exact neighbors l and r."),
                QuizQuestion("q_17_3", "What is the time complexity of LIS using the `tails` array + binary search?", listOf("O(n)", "O(n log n)", "O(n^2)", "O(2^n)"), 1, "Each of the n elements performs one O(log n) binary search on `tails`."),
            ),
        ),
        ChapterDef(
            id = "ch_18",
            number = 18,
            phase = LearningPhase.PHASE_4,
            title = "Tries and Advanced Strings",
            subtitle = "Prefix trees, bitwise XOR tries, KMP prefix function & Rabin-Karp",
            prerequisites = listOf("ch_02", "ch_05"),
            lessons = listOf(
                lesson(
                    "ch_18_l1", "ch_18", 1, "Trie (Prefix Tree) Implementation",
                    "Insert, search, and prefix-match strings in O(L) time.", 15, "O(L)", "O(ALPHABET * N)", "Prefix Tree",
                    "A Trie shares common prefixes across a dictionary of words, enabling autocomplete, spell-checking, and word-search pruning in time proportional to word length L.",
                    "Each node holds `children = arrayOfNulls<TrieNode>(26)` and a boolean `wordEnd` flag.",
                    "class TrieNode {\n    val next = arrayOfNulls<TrieNode>(26)\n    var wordEnd = false\n}\nfun insert(root: TrieNode, w: String) {\n    var cur = root\n    for (c in w) {\n        val idx = c - 'a'\n        if (cur.next[idx] == null) cur.next[idx] = TrieNode()\n        cur = cur.next[idx]!!\n    }\n    cur.wordEnd = true\n}",
                    "Do not confuse `startsWith` (path exists) with `search` (path exists AND `cur.wordEnd == true`)."
                ),
                lesson(
                    "ch_18_l2", "ch_18", 2, "Bitwise Trie for Maximum XOR",
                    "Insert 31-bit binary numbers MSB-first to maximize XOR in O(31).", 17, "O(31 * n)", "O(31 * n)", "MSB-First Greedy Trie",
                    "To maximize `x xor y`, greedily pick the opposite bit `1 - bit` at each level starting from bit 30 down to bit 0.",
                    "For offline queries (LC 1707), sort both numbers and queries by threshold `m`, inserting numbers <= `m` before querying the trie.",
                    "fun queryMaxXor(root: BitNode, x: Int): Int {\n    var cur = root; var ans = 0\n    for (b in 30 downTo 0) {\n        val bit = (x shr b) and 1\n        val want = 1 - bit\n        if (cur.child[want] != null) { ans = ans or (1 shl b); cur = cur.child[want]!! }\n        else cur = cur.child[bit]!!\n    }\n    return ans\n}",
                    "Always traverse from MSB (bit 30) to LSB (bit 0) because higher bits dominate the XOR value."
                ),
                lesson(
                    "ch_18_l3", "ch_18", 3, "KMP Algorithm & LPS Prefix Function",
                    "Match patterns in strict O(n + m) without backing up text pointer.", 18, "O(n + m)", "O(m)", "Longest Proper Prefix-Suffix",
                    "`lps[i]` stores the length of the longest proper prefix of `pattern[0..i]` that is also a suffix. On mismatch, jump pattern index `j = lps[j - 1]` instead of restarting at 0.",
                    "Shortest Palindrome (LC 214) runs KMP on `s + '#' + s.reversed()` to find the longest palindromic prefix in O(n)!",
                    "fun buildLps(p: String): IntArray {\n    val lps = IntArray(p.length); var len = 0; var i = 1\n    while (i < p.length) {\n        if (p[i] == p[len]) lps[i++] = ++len\n        else if (len > 0) len = lps[len - 1]\n        else lps[i++] = 0\n    }\n    return lps\n}",
                    "In Shortest Palindrome, the sentinel `#` between `s` and `s.reversed()` is mandatory so the prefix match cannot cross into the reversed half."
                ),
                lesson(
                    "ch_18_l4", "ch_18", 4, "Z-Algorithm & Rolling Hash (Rabin-Karp)",
                    "Compute linear-time prefix matches and O(1) substring hashes.", 15, "O(n + m)", "O(n)", "Rolling Polynomial Hash",
                    "Rolling hash encodes `s[l..r]` as a base-B polynomial mod M, letting you slide the window in O(1) and compare substrings in O(1) expected time.",
                    "Double hashing with two distinct moduli `(10^9+7, 10^9+9)` makes hash collisions astronomically unlikely.",
                    "// Hash slide: h = ((h - s[l] * powB) * BASE + s[r]) % MOD",
                    "Remember to add `+ MOD` before `% MOD` after subtraction so rolling hashes never go negative."
                ),
            ),
            quiz = listOf(
                QuizQuestion("q_18_1", "In a Bitwise XOR Trie, which bit order must numbers be inserted to maximize XOR?", listOf("LSB to MSB", "MSB to LSB", "Random order", "Sorted ascending"), 1, "Matching the opposite bit at the highest position contributes the largest power of 2 to the XOR."),
                QuizQuestion("q_18_2", "What does `lps[i]` represent in the KMP algorithm?", listOf("Last prime index", "Length of the longest proper prefix of pattern[0..i] that is also a suffix", "Number of vowels", "Total mismatches"), 1, "Knowing the longest border lets KMP resume without re-scanning already-matched text characters."),
                QuizQuestion("q_18_3", "Why is a separator `#` placed in `s + '#' + s.reversed()` for Shortest Palindrome?", listOf("To double the length", "To prevent the LPS border from exceeding s.length", "To make string length even", "To sort characters"), 1, "Without `#`, the matched prefix could overlap across the boundary and exceed s.length."),
            ),
        ),
    )
}
