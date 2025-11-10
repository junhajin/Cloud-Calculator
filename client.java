package calculator;

import java.io.*;
import java.net.*;
import java.util.Scanner;


public class client { 
    private static final String DEFAULT_IP = "localhost";
    private static final int DEFAULT_PORT = 1234;

    public static void main(String[] args) {
        String serverIP = DEFAULT_IP;
        int serverPort = DEFAULT_PORT;

        // 1. 서버 정보 설정 (파일 읽기 또는 기본값 사용)
        try (BufferedReader fileReader = new BufferedReader(new FileReader("server_info.dat"))) {
            serverIP = fileReader.readLine();
            String portLine = fileReader.readLine();
            if (portLine != null) {
                serverPort = Integer.parseInt(portLine.trim()); 
            }
            System.out.println("Server info loaded from file: " + serverIP + ":" + serverPort);
        } catch (FileNotFoundException e) {
            System.out.println("server_info.dat not found. Using default: " + DEFAULT_IP + ":" + DEFAULT_PORT);
        } catch (IOException | NumberFormatException e) {
            System.err.println("Error reading server info file. Using default: " + DEFAULT_IP + ":" + DEFAULT_PORT);
        }

        // 2. 서버에 연결 및 통신
        try (
            Socket socket = new Socket(serverIP, serverPort);
            // UTF-8 인코딩 명시 및 Auto-flush 활성화
            PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true); 
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            Scanner scanner = new Scanner(System.in)
        ) {
            System.out.println("Connected to the server. Enter command (e.g., ADD 10 20). Type 'exit' to quit:");
            
            while (true) {
                System.out.print("Client Command > ");
                String command = scanner.nextLine();
                
                if (command.equalsIgnoreCase("exit")) {
                    break;
                }

                out.println(command);

                // 서버 응답 수신
                String response = in.readLine();
                if (response != null) {
                    System.out.println("<<< Server Response: " + response);
                } else {
                    System.out.println("Server closed the connection.");
                    break;
                }
            }
        } catch (ConnectException e) {
            System.err.println("Connection refused. Is the server running at " + serverIP + ":" + serverPort + "?");
        } catch (UnknownHostException e) {
            System.err.println("Unknown host: " + serverIP);
        } catch (IOException e) {
            System.err.println("Client communication error: " + e.getMessage());
        }
    }
}