package library.library_management_system;
import javafx.application.Application;
import javafx.beans.binding.BooleanExpression;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.value.ObservableValue;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.collections.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.Optional;

    public class Main extends Application {

        // Database connection
        private Connection conn;

        // UI Components
        private TableView<Book> booksTable = new TableView<>();
        private TableView<User> usersTable = new TableView<>();
        private TableView<Transaction> transactionsTable = new TableView<>();

        private TextField bookSearchField = new TextField();
        private TextField userSearchField = new TextField();

        // Observable Lists for data
        private ObservableList<Book> bookData = FXCollections.observableArrayList();
        private ObservableList<User> userData = FXCollections.observableArrayList();
        private ObservableList<Transaction> transactionData = FXCollections.observableArrayList();

        // Current selections
        private Book selectedBook;
        private User selectedUser;

        public static void main(String[] args) {
            launch(args);
        }

        @Override
        public void start(Stage primaryStage) {
            try {
                initializeDB();
                createTables();

                TabPane tabPane = new TabPane();

                // Book Management Tab
                Tab booksTab = new Tab("Books", createBooksPane());
                booksTab.setClosable(false);

                // User Management Tab
                Tab usersTab = new Tab("Users", createUsersPane());
                usersTab.setClosable(false);

                // Transactions Tab
                Tab transactionsTab = new Tab("Transactions", createTransactionsPane());
                transactionsTab.setClosable(false);

                tabPane.getTabs().addAll(booksTab, usersTab, transactionsTab);

                Scene scene = new Scene(tabPane, 900, 600);
                primaryStage.setTitle("Library Management System");
                primaryStage.setScene(scene);
                primaryStage.show();

                refreshAllData();

            } catch (SQLException e) {
                showAlert("Database Error", "Failed to initialize database: " + e.getMessage());
            }
        }

        private void initializeDB() throws SQLException {
            conn = DriverManager.getConnection("jdbc:sqlite:library.db");
        }

        private void createTables() throws SQLException {
            Statement stmt = conn.createStatement();

            stmt.execute("CREATE TABLE IF NOT EXISTS books (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "title TEXT NOT NULL," +
                    "author TEXT NOT NULL," +
                    "isbn TEXT UNIQUE," +
                    "quantity INTEGER NOT NULL)");

            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "name TEXT NOT NULL," +
                    "email TEXT UNIQUE," +
                    "phone TEXT)");

            stmt.execute("CREATE TABLE IF NOT EXISTS transactions (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "book_id INTEGER NOT NULL," +
                    "user_id INTEGER NOT NULL," +
                    "borrow_date TEXT NOT NULL," +
                    "return_date TEXT," +
                    "FOREIGN KEY(book_id) REFERENCES books(id)," +
                    "FOREIGN KEY(user_id) REFERENCES users(id))");

            stmt.close();
        }

        private VBox createBooksPane() {
            // Book Table
            TableColumn<Book, Integer> idCol = new TableColumn<>("ID");
            idCol.setCellValueFactory(cellData -> {
                return cellData.getValue().idProperty().asObject();
            });

            TableColumn<Book, String> titleCol = new TableColumn<>("Title");
            titleCol.setCellValueFactory(cellData -> cellData.getValue().titleProperty());

            TableColumn<Book, String> authorCol = new TableColumn<>("Author");
            authorCol.setCellValueFactory(cellData -> cellData.getValue().authorProperty());

            TableColumn<Book, String> isbnCol = new TableColumn<>("ISBN");
            isbnCol.setCellValueFactory(cellData -> cellData.getValue().isbnProperty());

            TableColumn<Book, Integer> qtyCol = new TableColumn<>("Quantity");
            qtyCol.setCellValueFactory(cellData -> cellData.getValue().quantityProperty().asObject());

            booksTable.getColumns().addAll(idCol, titleCol, authorCol, isbnCol, qtyCol);
            booksTable.setItems(bookData);
            booksTable.getSelectionModel().selectedItemProperty().addListener(
                    (obs, oldSelection, newSelection) -> selectedBook = newSelection);

            // Search Panel
            HBox searchPanel = new HBox(10);
            bookSearchField.setPromptText("Search books...");
            bookSearchField.textProperty().addListener((obs, oldVal, newVal) -> refreshBookData());
            Button searchBtn = new Button("Search");
            searchBtn.setOnAction(e -> refreshBookData());

            searchPanel.getChildren().addAll(bookSearchField, searchBtn);
            searchPanel.setPadding(new Insets(10));
            searchPanel.setAlignment(Pos.CENTER_LEFT);

            // Action Buttons
            Button addBookBtn = new Button("Add Book");
            addBookBtn.setOnAction(e -> showAddBookDialog());

            Button editBookBtn = new Button("Edit Book");
            editBookBtn.setOnAction(e -> showEditBookDialog());

            Button deleteBookBtn = new Button("Delete Book");
            deleteBookBtn.setOnAction(e -> deleteBook());

            Button borrowBtn = new Button("Borrow");
            borrowBtn.setOnAction(e -> showBorrowDialog());

            Button returnBtn = new Button("Return");
            returnBtn.setOnAction(e -> returnBook());

            HBox buttonPanel = new HBox(10);
            buttonPanel.getChildren().addAll(addBookBtn, editBookBtn, deleteBookBtn, borrowBtn, returnBtn);
            buttonPanel.setPadding(new Insets(10));
            buttonPanel.setAlignment(Pos.CENTER);

            VBox booksPane = new VBox(10);
            booksPane.getChildren().addAll(searchPanel, booksTable, buttonPanel);
            booksPane.setPadding(new Insets(10));

            return booksPane;
        }

        private VBox createUsersPane() {
            // Similar structure to createBooksPane but for users
            // Implementation omitted for brevity
            return new VBox();
        }

        private VBox createTransactionsPane() {
            // Similar structure to createBooksPane but for transactions
            // Implementation omitted for brevity
            return new VBox();
        }

        private void refreshAllData() {
            refreshBookData();
            refreshUserData();
            refreshTransactionData();
        }

        private void refreshBookData() {
            try {
                bookData.clear();
                String searchTerm = bookSearchField.getText();
                String query = "SELECT * FROM books" +
                        (searchTerm.isEmpty() ? "" : " WHERE title LIKE ? OR author LIKE ? OR isbn LIKE ?");

                PreparedStatement pstmt = conn.prepareStatement(query);
                if (!searchTerm.isEmpty()) {
                    String likeTerm = "%" + searchTerm + "%";
                    pstmt.setString(1, likeTerm);
                    pstmt.setString(2, likeTerm);
                    pstmt.setString(3, likeTerm);
                }

                ResultSet rs = pstmt.executeQuery();
                while (rs.next()) {
                    bookData.add(new Book(
                            rs.getInt("id"),
                            rs.getString("title"),
                            rs.getString("author"),
                            rs.getString("isbn"),
                            rs.getInt("quantity")
                    ));
                }
                rs.close();
                pstmt.close();
            } catch (SQLException e) {
                showAlert("Database Error", "Failed to load books: " + e.getMessage());
            }
        }

        private void refreshUserData() {
            // Similar implementation to refreshBookData()
        }

        private void refreshTransactionData() {
            // Similar implementation to refreshBookData()
        }

        private void showAddBookDialog() {
            Dialog<Book> dialog = new Dialog<>();
            dialog.setTitle("Add New Book");

            GridPane grid = new GridPane();
            grid.setHgap(10);
            grid.setVgap(10);
            grid.setPadding(new Insets(20, 150, 10, 10));

            TextField titleField = new TextField();
            TextField authorField = new TextField();
            TextField isbnField = new TextField();
            TextField qtyField = new TextField();

            grid.add(new Label("Title:"), 0, 0);
            grid.add(titleField, 1, 0);
            grid.add(new Label("Author:"), 0, 1);
            grid.add(authorField, 1, 1);
            grid.add(new Label("ISBN:"), 0, 2);
            grid.add(isbnField, 1, 2);
            grid.add(new Label("Quantity:"), 0, 3);
            grid.add(qtyField, 1, 3);

            dialog.getDialogPane().setContent(grid);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

            dialog.setResultConverter(dialogButton -> {
                if (dialogButton == ButtonType.OK) {
                    return new Book(
                            0,
                            titleField.getText(),
                            authorField.getText(),
                            isbnField.getText(),
                            Integer.parseInt(qtyField.getText())
                    );
                }
                return null;
            });

            Optional<Book> result = dialog.showAndWait();
            result.ifPresent(book -> {
                try {
                    String sql = "INSERT INTO books (title, author, isbn, quantity) VALUES (?, ?, ?, ?)";
                    PreparedStatement pstmt = conn.prepareStatement(sql);
                    pstmt.setString(1, book.getTitle());
                    pstmt.setString(2, book.getAuthor());
                    pstmt.setString(3, book.getIsbn());
                    pstmt.setInt(4, book.getQuantity());
                    pstmt.executeUpdate();
                    pstmt.close();
                    refreshBookData();
                } catch (SQLException e) {
                    showAlert("Database Error", "Failed to add book: " + e.getMessage());
                }
            });
        }

        private void showEditBookDialog() {
            // Similar to showAddBookDialog but for editing
        }

        private void deleteBook() {
            if (selectedBook == null) {
                showAlert("No Selection", "Please select a book to delete.");
                return;
            }

            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Confirm Deletion");
            alert.setHeaderText("Delete Book");
            alert.setContentText("Are you sure you want to delete this book?");

            Optional<ButtonType> result = alert.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK) {
                try {
                    String sql = "DELETE FROM books WHERE id = ?";
                    PreparedStatement pstmt = conn.prepareStatement(sql);
                    pstmt.setInt(1, selectedBook.getId());
                    pstmt.executeUpdate();
                    pstmt.close();
                    refreshBookData();
                } catch (SQLException e) {
                    showAlert("Database Error", "Failed to delete book: " + e.getMessage());
                }
            }
        }

        private void showBorrowDialog() {
            // Implementation for borrowing books
        }

        private void returnBook() {
            // Implementation for returning books
        }

        private void showAlert(String title, String message) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        }

        public static class Book {
            private final SimpleIntegerProperty id;
            private final SimpleStringProperty title;
            private final SimpleStringProperty author;
            private final SimpleStringProperty isbn;
            private final SimpleIntegerProperty quantity;

            public Book(int id, String title, String author, String isbn, int quantity) {
                this.id = new SimpleIntegerProperty(id);
                this.title = new SimpleStringProperty(title);
                this.author = new SimpleStringProperty(author);
                this.isbn = new SimpleStringProperty(isbn);
                this.quantity = new SimpleIntegerProperty(quantity);
            }

            // Getters
            public int getId() {
                return id.get();
            }

            public int getQuantity() {
                return quantity.get();
            }

            public String getTitle() {
                return title.get();
            }

            public String getAuthor() {
                return author.get();
            }

            public String getIsbn() {
                return isbn.get();
            }

            // Property getters for bindings
            public SimpleIntegerProperty idProperty() {
                return id;
            }

            public SimpleIntegerProperty quantityProperty() {
                return quantity;
            }

            public SimpleStringProperty titleProperty() {
                return title;
            }

            public SimpleStringProperty authorProperty() {
                return author;
            }

            public SimpleStringProperty isbnProperty() {
                return isbn;
            }
        }


        public static class User {
            // User model class similar to Book
        }

        public static class Transaction {
            // Transaction model class
            private LocalDate borrowDate;
            private LocalDate returnDate;
            // Other fields omitted
        }
    }


