package calculator;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class server {
    private static final int PORT = 1234; 
    private static final int THREAD_COUNT = 10;

    public static void main(String[] args) {
        ExecutorService pool = Executors.newFixedThreadPool(THREAD_COUNT);
        
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Calculator Server is running on port " + PORT + "...");

            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("New client connected: " + clientSocket.getInetAddress().getHostAddress());
                pool.execute(new ClientHandler(clientSocket));
            }
        } catch (IOException e) {
            System.err.println("Server initialization error: " + e.getMessage());
        } finally {
            pool.shutdown();
        }
    }

  // 1. 클라이언트 처리 핸들러 (UTF-8 안정화 및 Buffer/Writer 사용) 
    static class ClientHandler implements Runnable {
        private Socket clientSocket;

        public ClientHandler(Socket socket) {
            this.clientSocket = socket;
        }

        @Override
        public void run() {
            try (
                // UTF-8 인코딩 명시
                BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream(), "UTF-8"));
                // UTF-8 인코딩 명시 및 Auto-flush 활성화 (true)
                PrintWriter out = new PrintWriter(new OutputStreamWriter(clientSocket.getOutputStream(), "UTF-8"), true); 
            ) {
                String clientCommand;
                
                while ((clientCommand = in.readLine()) != null) {
                    System.out.println("  [Client " + clientSocket.getPort() + "]  Command received: " + clientCommand);

                    String serverResponse = CalculatorProtocol.processCommand(clientCommand);

                    out.println(serverResponse); 
                    
                    System.out.println("  [Client " + clientSocket.getPort() + "] 📤 Response sent: " + serverResponse);
                }
            } catch (IOException e) {
                System.err.println("Client handler I/O Error: " + e.getMessage());
            } finally {
                try {
                    clientSocket.close();
                } catch (IOException e) { /* 무시 */ }
                System.out.println("Client " + clientSocket.getPort() + " disconnected.");
            }
        }
    }
    
    // --- 2. 프로토콜 및 계산 로직 (CalculatorProtocol) 
    static class CalculatorProtocol {
        private static final String SUCCESS_CODE = "200 OK"; 
        private static final String BAD_REQUEST_CODE = "400 BAD_REQUEST"; 
        private static final String NOT_IMPLEMENTED_CODE = "501 NOT_IMPLEMENTED"; 
        private static final String ARITHMETIC_ERROR_CODE = "403 ARITHMETIC_ERROR";
        private static final String INTERNAL_SERVER_ERROR = "500 INTERNAL_ERROR";

        public static String processCommand(String command) {
            try {
                String[] parts = command.trim().split("\\s+"); 
                
                if (parts.length == 0 || parts[0].isEmpty()) {
                    return BAD_REQUEST_CODE + " | ERROR_TYPE: EMPTY_COMMAND | MESSAGE: Command is empty.";
                }

                String operation = parts[0].toUpperCase();
                
                if (parts.length != 3) {
                    if (parts.length > 3) { return BAD_REQUEST_CODE + " | ERROR_TYPE: TOO_MANY_ARGUMENTS | MESSAGE: Too many arguments for " + operation + "."; } 
                    else { return BAD_REQUEST_CODE + " | ERROR_TYPE: INVALID_ARGUMENTS | MESSAGE: Not enough arguments provided."; }
                }

                double num1, num2;

                try {
                    num1 = Double.parseDouble(parts[1]);
                    num2 = Double.parseDouble(parts[2]);
                } catch (NumberFormatException e) {
                    return BAD_REQUEST_CODE + " | ERROR_TYPE: INVALID_FORMAT | MESSAGE: Arguments must be valid numbers.";
                }
                
                double result = 0;
                switch (operation) {
                    case "ADD": result = num1 + num2; break;
                    case "SUB": result = num1 - num2; break;
                    case "MUL": result = num1 * num2; break;
                    case "DIV":
                        if (num2 == 0) { return ARITHMETIC_ERROR_CODE + " | ERROR_TYPE: DIVIDE_BY_ZERO | MESSAGE: Cannot divide by zero."; }
                        result = num1 / num2;
                        break;
                    default: return NOT_IMPLEMENTED_CODE + " | ERROR_TYPE: UNKNOWN_OPERATION | MESSAGE: Operation " + operation + " is not supported.";
                }
                
                return SUCCESS_CODE + " | RESULT: " + result; 
                
            } catch (Exception e) {
                System.err.println("CRITICAL ERROR in CalculatorProtocol: " + e.getMessage());
                e.printStackTrace(); 
                return INTERNAL_SERVER_ERROR + " | ERROR_TYPE: SERVER_EXCEPTION | MESSAGE: An unexpected error occurred on the server.";
            }
        }
    }
}