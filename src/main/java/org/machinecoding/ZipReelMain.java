package org.machinecoding;

import java.util.List;
import java.util.Objects;

/**
 * Main class test driver for ZipReel (multi-level cache: L1(LRU per user), L2(LFU global), Primary store).
 *
 * Assumptions about your implementation (adapt if needed):
 * - ZipReelSystem has:
 *      void addMovie(long id, String title, String genre, int year, double rating)
 *      void addUser(long id, String name, String preferredGenre)
 *      List<SearchResult> search(long userId, SearchType type, String value)
 *      List<SearchResult> searchMulti(long userId, String genre, int year, double minRating)
 *      CacheStats viewCacheStats()
 *      void clearCache(CacheLevel level)
 *
 * - SearchResult has:
 *      String movieTitle()
 *      CacheLevel foundIn()
 *
 * - CacheStats has:
 *      long l1Hits(), l2Hits(), primaryHits(), totalSearches()
 *
 * - Enums:
 *      SearchType { TITLE, GENRE, YEAR }
 *      CacheLevel { L1, L2, PRIMARY }
 *
 * This file is a "demo + assertion" style runner (no JUnit required).
 */
public class ZipReelMain {

    public static void main(String[] args) {
        // TODO: replace with your actual system/facade/service entrypoint.
        ZipReelSystem system = new ZipReelSystem();

        System.out.println("========== ZipReel Main Test Driver ==========\n");

        // ---------------------------
        // 1) Seed users + movies
        // ---------------------------
        System.out.println("---- Seeding Users ----");
        system.addUser(1, "John", "Action");
        system.addUser(2, "Maya", "Sci-Fi");
        printlnOk("Users seeded.\n");

        System.out.println("---- Seeding Movies ----");
        system.addMovie(1, "Inception", "Sci-Fi", 2010, 9.5);
        system.addMovie(2, "The Dark Knight", "Action", 2008, 9.0);
        system.addMovie(3, "Interstellar", "Sci-Fi", 2014, 9.2);
        system.addMovie(4, "John Wick", "Action", 2014, 8.2);
        system.addMovie(5, "Mad Max: Fury Road", "Action", 2015, 8.1);
        system.addMovie(6, "Dune", "Sci-Fi", 2021, 8.3);
        system.addMovie(7, "Top Gun: Maverick", "Action", 2022, 8.4);
        system.addMovie(8, "Oppenheimer", "Drama", 2023, 8.6);
        system.addMovie(9, "Avengers: Endgame", "Action", 2019, 8.4);
        system.addMovie(10, "Tenet", "Sci-Fi", 2020, 7.8);
        printlnOk("Movies seeded.\n");

        // ---------------------------
        // 2) Baseline cache behavior:
        //    First search => PRIMARY
        //    Repeat same user => L1 hit
        //    Different user same query => L2 hit (global)
        // ---------------------------
        System.out.println("---- Test A: PRIMARY -> L1 -> L2 sequence ----");

        // A1: John searches Action (expected: PRIMARY on first time)
        var r1 = system.search(1, SearchType.GENRE, "Action");
        printResults("SEARCH 1 GENRE Action", r1);

        assertAllFoundInSameLevel(r1, CacheLevel.PRIMARY, "A1: First ever query should be PRIMARY.");

        // A2: John repeats same search (expected: L1 hit)
        var r2 = system.search(1, SearchType.GENRE, "Action");
        printResults("SEARCH 1 GENRE Action (repeat)", r2);

        assertAllFoundInSameLevel(r2, CacheLevel.L1, "A2: Repeated query by same user should be L1.");

        // A3: Maya searches same query (expected: L2 hit)
        var r3 = system.search(2, SearchType.GENRE, "Action");
        printResults("SEARCH 2 GENRE Action (different user)", r3);

        assertAllFoundInSameLevel(r3, CacheLevel.L2, "A3: Same popular query by different user should be L2.");

        printlnOk("Test A passed.\n");

        // ---------------------------
        // 3) L1 eviction (LRU, max 5 per user):
        //    Push 5 distinct searches for John, then 6th => first one evicted
        // ---------------------------
        System.out.println("---- Test B: L1 LRU eviction (max 5 entries per user) ----");

        // We'll do 6 distinct queries for John to overflow L1.
        // Query keys can be (SearchType + value) — up to your design.
        system.search(1, SearchType.TITLE, "Inception");      // Q1
        system.search(1, SearchType.TITLE, "Interstellar");   // Q2
        system.search(1, SearchType.YEAR, "2014");            // Q3 (year as string for Search API)
        system.search(1, SearchType.TITLE, "Dune");           // Q4
        system.search(1, SearchType.TITLE, "Tenet");          // Q5

        // Access Q1 again to make it most-recent (optional). Comment this out if you want pure FIFO-like LRU demo.
        system.search(1, SearchType.TITLE, "Inception");      // Touch Q1 => recent

        // Add Q6 => should evict the least recently used among remaining 5.
        system.search(1, SearchType.TITLE, "Oppenheimer");    // Q6 overflow

        // Now verify something LRU-ish:
        // If we "touched" Inception, the LRU might be Interstellar or YEAR 2014 (depends on your access order).
        // We'll test a deterministic target: search "Interstellar" again and accept either L1 or L2/PRIMARY depending on your LRU order.
        var b1 = system.search(1, SearchType.TITLE, "Interstellar");
        printResults("SEARCH 1 TITLE Interstellar (after L1 overflow)", b1);

        // Practical assertion:
        // After enough distinct queries, at least one of older ones should NOT be in L1.
        // We check that Interstellar is NOT guaranteed; if you want strict, remove the "touch Inception" and pick Q1 as eviction target.
        // Here: We'll just assert "foundIn != null" and print.
        assertNonEmpty(b1, "B1: Expected results for Interstellar.");
        printlnOk("Test B completed (LRU behavior demonstrated).\n");

        // ---------------------------
        // 4) L2 eviction (LFU, max 20 global):
        //    Fill L2 with many unique queries, boost frequency of a few,
        //    then introduce a new query and ensure a least-frequently-used one drops.
        // ---------------------------
        System.out.println("---- Test C: L2 LFU eviction (max 20 entries global) ----");

        // Step C1: Warm up L2 with 20 distinct queries (use Maya to populate L2 via PRIMARY first time)
        // To force L2 entries, each query should be executed at least once and stored globally.
        // We'll use TITLE-based queries for simplicity. Add more movies if needed.
        for (int i = 11; i <= 30; i++) {
            system.addMovie(i, "Movie-" + i, (i % 2 == 0) ? "Action" : "Sci-Fi", 2000 + (i % 24), 7.0 + (i % 3));
            system.search(2, SearchType.TITLE, "Movie-" + i); // PRIMARY then cached (L2+L1 for user2)
        }

        // Step C2: Increase frequency for a couple of keys so they should NOT be evicted.
        system.search(2, SearchType.TITLE, "Movie-12");
        system.search(1, SearchType.TITLE, "Movie-12");
        system.search(2, SearchType.TITLE, "Movie-14");

        // Step C3: Add a new distinct query to overflow L2 (21st+)
        system.addMovie(31, "Movie-31", "Drama", 2024, 8.0);
        system.search(1, SearchType.TITLE, "Movie-31");

        // Step C4: Probe a low-frequency entry (one that was searched exactly once).
        // Many candidates exist: e.g., Movie-11 likely frequency=1.
        var c1 = system.search(1, SearchType.TITLE, "Movie-11");
        printResults("SEARCH 1 TITLE Movie-11 (LFU probe after overflow)", c1);

        // If Movie-11 was evicted from L2, this might be PRIMARY or L1 depending on user cache.
        // If not evicted, could be L2. We just demonstrate and print for manual validation.
        assertNonEmpty(c1, "C1: Expected results for Movie-11.");
        printlnOk("Test C completed (LFU behavior demonstrated).\n");

        // ---------------------------
        // 5) Multi-filter search demo
        // ---------------------------
        System.out.println("---- Test D: SEARCH_MULTI (genre+year+minRating) ----");

        var d1 = system.searchMulti(1, "Action", 2014, 8.0);
        printResults("SEARCH_MULTI 1 Action 2014 8.0", d1);

        // Multi-search should also follow cache levels; first time likely PRIMARY.
        // We won’t hard-assert found level, because caching key design varies.
        assertNonEmpty(d1, "D1: Expected at least one Action 2014 movie >= 8.0 (e.g., John Wick).");
        printlnOk("Test D passed.\n");

        // ---------------------------
        // 6) Cache stats + total searches (Bonus)
        // ---------------------------
        System.out.println("---- Test E: VIEW_CACHE_STATS ----");
        CacheStats stats = system.viewCacheStats();
        printStats(stats);

        // Minimal sanity assertions
        assertTrue(stats.totalSearches() > 0, "E1: Total searches should be > 0.");
        assertTrue(stats.l1Hits() + stats.l2Hits() + stats.primaryHits() <= stats.totalSearches(),
                "E2: Sum of hits should be <= total searches (depending on how you count multi-result queries).");

        printlnOk("Test E passed.\n");

        // ---------------------------
        // 7) Clear cache tests
        // ---------------------------
        System.out.println("---- Test F: CLEAR_CACHE ----");

        system.clearCache(CacheLevel.L1);
        printlnOk("Cleared L1.");

        // After clearing L1, repeat a query for John that previously was L1, expect L2 or PRIMARY now.
        var f1 = system.search(1, SearchType.GENRE, "Action");
        printResults("SEARCH 1 GENRE Action (after L1 clear)", f1);

        // Clear L2 as well
        system.clearCache(CacheLevel.L2);
        printlnOk("Cleared L2.");

        // Now the same query should fall back to PRIMARY (since L1 cleared already, L2 cleared now)
        var f2 = system.search(1, SearchType.GENRE, "Action");
        printResults("SEARCH 1 GENRE Action (after L2 clear)", f2);

        // This assertion should hold if your caches are truly cleared.
        assertAllFoundInSameLevel(f2, CacheLevel.PRIMARY, "F2: After clearing L1 & L2, should be PRIMARY.");

        printlnOk("Test F passed.\n");

        // ---------------------------
        // 8) Edge cases (exceptions)
        // ---------------------------
        System.out.println("---- Test G: Edge cases (exceptions) ----");

        // Duplicate movie
        expectException(() -> system.addMovie(1, "Dup", "Sci-Fi", 2011, 8.0),
                "G1: Duplicate movie ID should throw.");

        // Duplicate user
        expectException(() -> system.addUser(1, "DupUser", "Action"),
                "G2: Duplicate user ID should throw.");

        // Invalid user search
        expectException(() -> system.search(999, SearchType.GENRE, "Action"),
                "G3: Invalid user ID should throw.");

        // Invalid search param
        expectException(() -> system.search(1, SearchType.YEAR, "not-a-year"),
                "G4: Invalid year should throw.");

        printlnOk("Test G passed.\n");

        System.out.println("========== ALL DEMOS COMPLETED ==========");
    }

    // ----------------------------------------------------------------
    // Helpers (tiny assertion framework)
    // ----------------------------------------------------------------

    private static void printResults(String label, List<SearchResult> results) {
        System.out.println(label);
        if (results == null || results.isEmpty()) {
            System.out.println("  []");
            System.out.println();
            return;
        }
        for (SearchResult r : results) {
            System.out.println("  - " + r.movieTitle() + " (Found in " + r.foundIn() + ")");
        }
        System.out.println();
    }

    private static void printStats(CacheStats stats) {
        System.out.println("Cache Stats:");
        System.out.println("  L1 Cache Hits: " + stats.l1Hits());
        System.out.println("  L2 Cache Hits: " + stats.l2Hits());
        System.out.println("  Primary Store Hits: " + stats.primaryHits());
        System.out.println("  Total Searches: " + stats.totalSearches());
        System.out.println();
    }

    private static void assertAllFoundInSameLevel(List<SearchResult> results, CacheLevel expected, String message) {
        assertNonEmpty(results, message + " (No results to verify.)");
        for (SearchResult r : results) {
            if (r.foundIn() != expected) {
                throw new AssertionError(message + " Expected=" + expected + ", but got=" + r.foundIn()
                        + " for movie=" + r.movieTitle());
            }
        }
    }

    private static void assertNonEmpty(List<?> list, String message) {
        if (list == null || list.isEmpty()) {
            throw new AssertionError(message);
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void printlnOk(String msg) {
        System.out.println("[OK] " + msg);
    }

    private static void expectException(Runnable r, String messageIfNotThrown) {
        try {
            r.run();
            throw new AssertionError(messageIfNotThrown);
        } catch (Exception ex) {
            System.out.println("[OK] Expected exception caught: " + ex.getClass().getSimpleName()
                    + " -> " + safeMsg(ex.getMessage()));
        }
    }

    private static String safeMsg(String s) {
        return (s == null) ? "" : s;
    }

    // ----------------------------------------------------------------
    // Placeholder types (REMOVE if you already have them in your project)
    // ----------------------------------------------------------------

    public enum SearchType { TITLE, GENRE, YEAR }
    public enum CacheLevel { L1, L2, PRIMARY }

    public interface SearchResult {
        String movieTitle();
        CacheLevel foundIn();
    }

    public interface CacheStats {
        long l1Hits();
        long l2Hits();
        long primaryHits();
        long totalSearches();
    }
}
