import java.sql.*;

/** Creates (or recreates) the throwaway local database used by the demo. */
public class CreateDemoDb {
    public static void main(String[] args) throws Exception {
        String url = "jdbc:postgresql://localhost:5432/postgres";
        try (Connection c = DriverManager.getConnection(url, "postgres", "root");
             Statement s = c.createStatement()) {

            try (ResultSet rs = s.executeQuery(
                    "SELECT 1 FROM pg_database WHERE datname = 'eventconnect_demo'")) {
                if (rs.next()) {
                    System.out.println("eventconnect_demo already exists — dropping so the demo starts clean");
                    s.execute("""
                            SELECT pg_terminate_backend(pid) FROM pg_stat_activity
                            WHERE datname = 'eventconnect_demo' AND pid <> pg_backend_pid()
                            """);
                    s.execute("DROP DATABASE eventconnect_demo");
                }
            }
            s.execute("CREATE DATABASE eventconnect_demo");
            System.out.println("CREATED eventconnect_demo");
        }
    }
}
