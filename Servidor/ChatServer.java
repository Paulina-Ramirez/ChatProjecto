package Servidor;

import java.net.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONObject;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ChatServer {
    
    private static final int PUERTO_TCP = 9999;
    private static final int PUERTO_UDP = 9998;
    
    private static List<InfoCliente> clientes = new CopyOnWriteArrayList<>();
    private static DatagramSocket socketUDP;
    private static Random random = new Random();
    private static Map<String, List<String>> grupos = new ConcurrentHashMap<>();
    
    static class InfoCliente {
        Socket socketTCP;
        String nombre;
        InetAddress direccionUDP;
        int puertoUDP;
        PrintWriter salida;
        List<String> grupos;
        
        InfoCliente(Socket socketTCP, String nombre, InetAddress direccionUDP, int puertoUDP, PrintWriter salida) {
            this.socketTCP = socketTCP;
            this.nombre = nombre;
            this.direccionUDP = direccionUDP;
            this.puertoUDP = puertoUDP;
            this.salida = salida;
            this.grupos = new CopyOnWriteArrayList<>();
        }
    }
    
    private static void logConexion(String nombre) {
        String hora = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        System.out.println("[" + hora + "] " + nombre + " se ha conectado");
    }
    
    private static void logDesconexion(String nombre) {
        String hora = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        System.out.println("[" + hora + "] " + nombre + " se ha desconectado");
    }
    
    static class ManejadorCliente extends Thread {
        private Socket socket;
        private PrintWriter salida;
        private BufferedReader entrada;
        private InfoCliente miInfo;
        
        ManejadorCliente(Socket socket, InfoCliente info) {
            this.socket = socket;
            this.miInfo = info;
            this.salida = info.salida;
        }
        
        @Override
        public void run() {
            try {
                entrada = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
                String linea;
                while ((linea = entrada.readLine()) != null) {
                    procesarComando(linea);
                }
            } catch (IOException e) {
                // Cliente desconectado
            } finally {
                for (String grupo : miInfo.grupos) {
                    List<String> miembros = grupos.get(grupo);
                    if (miembros != null) {
                        miembros.remove(miInfo.nombre);
                        if (miembros.isEmpty()) {
                            grupos.remove(grupo);
                        }
                    }
                }
                clientes.remove(miInfo);
                logDesconexion(miInfo.nombre);
                
                String mensajeSistema = "{\"tipo\":\"sistema\",\"contenido\":\"" + miInfo.nombre + " abandonó el chat\"}";
                for (InfoCliente c : clientes) {
                    try { c.salida.println(mensajeSistema); } catch(Exception e) {}
                }
                try { socket.close(); } catch(IOException e) {}
                enviarListaUsuariosATodos();
            }
        }
        
        private void procesarComando(String cmd) {
            try {
                if (cmd.equals("/list")) {
                    enviarListaUsuariosATodos();
                }
                else if (cmd.equals("/ver_grupos")) {
                    enviarListaGrupos();
                }
                else if (cmd.startsWith("/crear_grupo ")) {
                    String resto = cmd.substring(13);
                    String[] parts = resto.split("\\|");
                    String nombre = parts[0].trim();
                    String miembrosStr = parts.length > 1 ? parts[1] : "";
                    
                    if (grupos.containsKey(nombre)) {
                        salida.println("{\"tipo\":\"error\",\"contenido\":\"El grupo ya existe\"}");
                        return;
                    }
                    
                    List<String> miembros = new CopyOnWriteArrayList<>();
                    miembros.add(miInfo.nombre);
                    
                    if (!miembrosStr.isEmpty()) {
                        String[] miembrosArray = miembrosStr.split(",");
                        for (String m : miembrosArray) {
                            String miembroTrim = m.trim();
                            if (!miembroTrim.isEmpty() && !miembros.contains(miembroTrim)) {
                                miembros.add(miembroTrim);
                            }
                        }
                    }
                    
                    grupos.put(nombre, miembros);
                    miInfo.grupos.add(nombre);
                    
                    for (String miembro : miembros) {
                        for (InfoCliente c : clientes) {
                            if (c.nombre.equals(miembro)) {
                                if (!c.grupos.contains(nombre)) c.grupos.add(nombre);
                                c.salida.println("/grupo_nuevo " + nombre);
                                break;
                            }
                        }
                    }
                }
                else if (cmd.startsWith("/broadcast ")) {
                    String jsonStr = cmd.substring(11);
                    String mensajeCompleto = "/mensaje " + jsonStr;
                    for (InfoCliente c : clientes) {
                        if (!c.nombre.equals(miInfo.nombre)) {
                            c.salida.println(mensajeCompleto);
                        }
                    }
                }
                else if (cmd.startsWith("/unicast ")) {
                    String resto = cmd.substring(9);
                    int separatorPos = resto.indexOf("||");
                    if (separatorPos > 0) {
                        String destino = resto.substring(0, separatorPos).trim();
                        String jsonStr = resto.substring(separatorPos + 2);
                        String mensajeCompleto = "/mensaje " + jsonStr;
                        boolean encontrado = false;
                        for (InfoCliente c : clientes) {
                            if (c.nombre.equals(destino)) {
                                c.salida.println(mensajeCompleto);
                                encontrado = true;
                                break;
                            }
                        }
                        if (!encontrado) {
                            miInfo.salida.println("{\"tipo\":\"error\",\"contenido\":\"Usuario '" + destino + "' no encontrado\"}");
                        }
                    }
                }
                else if (cmd.startsWith("/multicast ")) {
                    String resto = cmd.substring(10);
                    int separatorPos = resto.indexOf("||");
                    if (separatorPos > 0) {
                        String grupo = resto.substring(0, separatorPos).trim();
                        String jsonStr = resto.substring(separatorPos + 2);
                        
                        if (!grupos.containsKey(grupo)) {
                            miInfo.salida.println("{\"tipo\":\"error\",\"contenido\":\"Grupo '" + grupo + "' no existe\"}");
                            return;
                        }
                        
                        List<String> miembros = grupos.get(grupo);
                        String mensajeCompleto = "/mensaje " + jsonStr;
                        
                        for (String miembro : miembros) {
                            if (miembro.equals(miInfo.nombre)) continue;
                            for (InfoCliente c : clientes) {
                                if (c.nombre.equals(miembro)) {
                                    c.salida.println(mensajeCompleto);
                                    break;
                                }
                            }
                        }
                    }
                }
                else if (cmd.startsWith("/anycast ")) {
                    String jsonStr = cmd.substring(9);
                    JSONObject json = new JSONObject(jsonStr);
                    json.put("tipo", "anycast");
                    
                    List<InfoCliente> candidatos = new ArrayList<>();
                    for (InfoCliente c : clientes) {
                        if (!c.nombre.equals(miInfo.nombre)) candidatos.add(c);
                    }
                    
                    if (!candidatos.isEmpty()) {
                        InfoCliente elegido = candidatos.get(random.nextInt(candidatos.size()));
                        String mensajeCompleto = "/mensaje " + json.toString();
                        elegido.salida.println(mensajeCompleto);
                        miInfo.salida.println("{\"tipo\":\"anycast_confirmado\",\"contenido\":\"Mensaje enviado a " + elegido.nombre + "\"}");
                    } else {
                        miInfo.salida.println("{\"tipo\":\"error\",\"contenido\":\"No hay otros usuarios disponibles\"}");
                    }
                }
            } catch(Exception e) {
                miInfo.salida.println("{\"tipo\":\"error\",\"contenido\":\"" + e.getMessage() + "\"}");
            }
        }
        
        private void enviarListaUsuariosATodos() {
            StringBuilder lista = new StringBuilder("/lista_usuarios ");
            for (int i = 0; i < clientes.size(); i++) {
                if (i > 0) lista.append(",");
                lista.append(clientes.get(i).nombre);
            }
            String listaStr = lista.toString();
            for (InfoCliente c : clientes) c.salida.println(listaStr);
        }
        
        private void enviarListaGrupos() {
            for (String grupo : miInfo.grupos) salida.println("/grupo_lista " + grupo);
        }
    }
    
    static class UDPListener extends Thread {
        @Override
        public void run() {
            try {
                socketUDP = new DatagramSocket(PUERTO_UDP);
                byte[] buffer = new byte[65536];
                
                while (true) {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    socketUDP.receive(packet);
                    String mensaje = new String(packet.getData(), 0, packet.getLength(), "UTF-8");
                    
                    try {
                        JSONObject json = new JSONObject(mensaje);
                        String tipo = json.getString("tipo");
                        String emisor = json.getString("emisor");
                        String mensajeCompleto = "/mensaje " + mensaje;
                        
                        if (tipo.equals("broadcast")) {
                            for (InfoCliente c : clientes) {
                                if (!c.nombre.equals(emisor)) {
                                    DatagramPacket outPacket = new DatagramPacket(
                                        mensajeCompleto.getBytes("UTF-8"), mensajeCompleto.length(),
                                        c.direccionUDP, c.puertoUDP);
                                    socketUDP.send(outPacket);
                                }
                            }
                        } 
                        else if (tipo.equals("unicast")) {
                            String destino = json.getString("destino");
                            for (InfoCliente c : clientes) {
                                if (c.nombre.equals(destino)) {
                                    DatagramPacket outPacket = new DatagramPacket(
                                        mensajeCompleto.getBytes("UTF-8"), mensajeCompleto.length(),
                                        c.direccionUDP, c.puertoUDP);
                                    socketUDP.send(outPacket);
                                    break;
                                }
                            }
                        }
                        else if (tipo.equals("multicast")) {
                            String grupo = json.getString("grupo");
                            if (grupos.containsKey(grupo)) {
                                List<String> miembros = grupos.get(grupo);
                                for (String miembro : miembros) {
                                    if (miembro.equals(emisor)) continue;
                                    for (InfoCliente c : clientes) {
                                        if (c.nombre.equals(miembro)) {
                                            DatagramPacket outPacket = new DatagramPacket(
                                                mensajeCompleto.getBytes("UTF-8"), mensajeCompleto.length(),
                                                c.direccionUDP, c.puertoUDP);
                                            socketUDP.send(outPacket);
                                            break;
                                        }
                                    }
                                }
                            }
                        }
                    } catch(Exception e) {}
                }
            } catch(Exception e) {}
        }
    }
    
    private static void enviarListaUsuariosATodos() {
        StringBuilder lista = new StringBuilder("/lista_usuarios ");
        for (int i = 0; i < clientes.size(); i++) {
            if (i > 0) lista.append(",");
            lista.append(clientes.get(i).nombre);
        }
        String listaStr = lista.toString();
        for (InfoCliente c : clientes) c.salida.println(listaStr);
    }
    
    private static String getLocalIP() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (!addr.isLoopbackAddress() && addr.isSiteLocalAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch(Exception e) {}
        return "127.0.0.1";
    }
    
    public static void main(String[] args) {
        String ipLocal = getLocalIP();
        System.out.println("Servidor Chat");
        System.out.println("IP: " + ipLocal);
        System.out.println("Puerto TCP: " + PUERTO_TCP);
        System.out.println("Puerto UDP: " + PUERTO_UDP);
        System.out.println("----------------------------------------");
        
        new UDPListener().start();
        
        try (ServerSocket server = new ServerSocket(PUERTO_TCP, 50, InetAddress.getByName("0.0.0.0"))) {
            while (true) {
                Socket clientSocket = server.accept();
                BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream(), "UTF-8"));
                PrintWriter out = new PrintWriter(new OutputStreamWriter(clientSocket.getOutputStream(), "UTF-8"), true);
                
                String nombre = in.readLine();
                int puertoUDP = Integer.parseInt(in.readLine());
                InetAddress ipUDP = clientSocket.getInetAddress();
                
                boolean nombreExiste = false;
                for (InfoCliente c : clientes) {
                    if (c.nombre.equals(nombre)) { nombreExiste = true; break; }
                }
                
                if (nombreExiste) {
                    out.println("{\"tipo\":\"error\",\"contenido\":\"El nombre '" + nombre + "' ya está en uso\"}");
                    clientSocket.close();
                    continue;
                }
                
                InfoCliente nuevo = new InfoCliente(clientSocket, nombre, ipUDP, puertoUDP, out);
                clientes.add(nuevo);
                out.println("{\"tipo\":\"conexion\",\"contenido\":\"Conectado como " + nombre + "\"}");
                
                logConexion(nombre);
                
                String mensajeSistema = "{\"tipo\":\"sistema\",\"contenido\":\"" + nombre + " se unió al chat\"}";
                for (InfoCliente c : clientes) {
                    if (c != nuevo) c.salida.println(mensajeSistema);
                }
                
                enviarListaUsuariosATodos();
                
                for (Map.Entry<String, List<String>> entry : grupos.entrySet()) {
                    if (entry.getValue().contains(nombre)) {
                        nuevo.grupos.add(entry.getKey());
                        out.println("/grupo_nuevo " + entry.getKey());
                    }
                }
                
                new ManejadorCliente(clientSocket, nuevo).start();
            }
        } catch(Exception e) {
            System.err.println("Error: " + e.getMessage());
        }
    }
}
