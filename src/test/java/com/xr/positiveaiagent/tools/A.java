package com.xr.positiveaiagent.tools;
import org.junit.jupiter.api.Test;

import java.util.Scanner;
public class A {
        public static int longestRepeatedSubstring(String s) {
            if (s == null || s.length() < 2) {
                return 0;
            }
            int n = s.length();
            // lcp[i][j]：后缀 s[i..] 与 s[j..] 的最长公共前缀
            int[][] lcp = new int[n + 1][n + 1];
            for (int i = n - 1; i >= 0; i--) {
                for (int j = n - 1; j >= 0; j--) {
                    if (s.charAt(i) == s.charAt(j)) {
                        lcp[i][j] = lcp[i + 1][j + 1] + 1;
                    }
                }
            }
            int ans = 0;
            for (int i = 0; i < n; i++) {
                // 半段长 k，整段长 2k
                for (int k = 1; i + 2 * k <= n; k++) {
                    if (lcp[i][i + k] >= k) {
                        ans = Math.max(ans, 2 * k);
                    }
                }
            }
            return ans;
        }
        @Test
        public void a() {
            Scanner sc = new Scanner(System.in);
            String s = sc.nextLine().trim();
            // 兼容带引号的输入，例如 "ababc"
            if (s.length() >= 2 && s.charAt(0) == '"' && s.charAt(s.length() - 1) == '"') {
                s = s.substring(1, s.length() - 1);
            }
            System.out.println(longestRepeatedSubstring(s));
            sc.close();
        }
}
