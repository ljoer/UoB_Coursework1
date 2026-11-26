package newbank.server;

import com.password4j.Password;

    public final class PasswordHasher {

        private PasswordHasher() {
            // Utility class
        }

        public static String hash(String password) {
            if (password == null || password.isEmpty()) {
                throw new IllegalArgumentException("Password must not be empty.");
            }

            return Password.hash(password)
                    .withArgon2()
                    .getResult();
        }

        public static boolean verify(String password, String storedHash) {
            if (password == null || storedHash == null || storedHash.isBlank()) {
                return false;
            }

            return Password.check(password, storedHash)
                    .withArgon2();
        }
    }

