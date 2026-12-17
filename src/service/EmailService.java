package service;

import model.Bill;
import model.Patient;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** Sends generated bills through an SMTP server configured with environment variables. */
public final class EmailService {
    private EmailService() { }

    public static void sendBill(Patient patient, Bill bill) throws IOException {
        String host=env("MAIL_HOST"), user=env("MAIL_USER"), password=env("MAIL_PASSWORD");
        String from=env("MAIL_FROM");
        String configuredPort=env("MAIL_PORT");
        int port;
        try { port=configuredPort.isEmpty()?587:Integer.parseInt(configuredPort); }
        catch (NumberFormatException e) { throw new IOException("MAIL_PORT must be 465 (implicit TLS) or 587 (STARTTLS)"); }
        if (host.isEmpty() || user.isEmpty() || password.isEmpty() || from.isEmpty())
            throw new IOException("SMTP is not configured (set MAIL_HOST, MAIL_PORT, MAIL_USER, MAIL_PASSWORD, and MAIL_FROM)");
        if (port!=465 && port!=587) throw new IOException("MAIL_PORT must be 465 or 587");

        Socket socket=port==465 ? SSLSocketFactory.getDefault().createSocket(host,port) : new Socket(host,port);
        try {
            Smtp smtp=new Smtp(socket);
            smtp.expect(220);
            smtp.command("EHLO carepoint.local",250);
            if(port==587) {
                smtp.command("STARTTLS",220);
                SSLSocket tls=(SSLSocket)((SSLSocketFactory)SSLSocketFactory.getDefault()).createSocket(socket,host,port,true);
                tls.startHandshake(); socket=tls; smtp=new Smtp(socket);
                smtp.command("EHLO carepoint.local",250);
            }
            smtp.command("AUTH LOGIN",334);
            smtp.command(Base64.getEncoder().encodeToString(user.getBytes(StandardCharsets.UTF_8)),334);
            smtp.command(Base64.getEncoder().encodeToString(password.getBytes(StandardCharsets.UTF_8)),235);
            smtp.command("MAIL FROM:<"+from+">",250);
            smtp.command("RCPT TO:<"+patient.getEmail()+">",250,251);
            smtp.command("DATA",354);
            String invoice="HOSPITAL BILL\r\nBill ID: "+bill.getBillId()+"\r\nPatient: "+patient.getName()+" ("+patient.getId()+")\r\n"
                    +"Consultation: "+bill.getConsultationFee()+"\r\nRoom stay ("+bill.getRoomDays()+" days): "+(bill.getRoomDays()*1500.0)+"\r\n"
                    +"Medicine: "+bill.getMedicineCost()+"\r\nTOTAL: "+bill.getTotalAmount()+"\r\n";
            String boundary="carepoint-"+bill.getBillId();
            String attachment=Base64.getMimeEncoder(76,"\r\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(invoice.getBytes(StandardCharsets.UTF_8));
            String body="Hello "+patient.getName()+",\r\n\r\nYour hospital bill is ready. The invoice is attached.\r\n\r\n"
                    +"--"+boundary+"\r\nContent-Type: text/plain; charset=UTF-8\r\nContent-Transfer-Encoding: 8bit\r\n\r\n"
                    +"Your CarePoint bill "+bill.getBillId()+" has total charges of "+bill.getTotalAmount()+".\r\n"
                    +"--"+boundary+"\r\nContent-Type: text/plain; name=\"Bill_"+bill.getBillId()+".txt\"\r\n"
                    +"Content-Disposition: attachment; filename=\"Bill_"+bill.getBillId()+".txt\"\r\nContent-Transfer-Encoding: base64\r\n\r\n"
                    +attachment+"\r\n--"+boundary+"--\r\n";
            String message="From: CarePoint <"+from+">\r\nTo: <"+patient.getEmail()+">\r\n"
                    +"Subject: Your CarePoint bill "+bill.getBillId()+"\r\nMIME-Version: 1.0\r\n"
                    +"Content-Type: multipart/mixed; boundary=\""+boundary+"\"\r\n\r\n"+body;
            for(String line:message.split("\\r\\n",-1)) smtp.write(line.startsWith(".")?"."+line:line);
            smtp.write("."); smtp.expect(250);
            smtp.command("QUIT",221);
        } finally { socket.close(); }
    }

    private static String env(String name) { String value=System.getenv(name); return value==null?"":value.trim(); }

    private static final class Smtp {
        private final BufferedReader in;
        private final BufferedWriter out;
        Smtp(Socket socket) throws IOException {
            in=new BufferedReader(new InputStreamReader(socket.getInputStream(),StandardCharsets.UTF_8));
            out=new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(),StandardCharsets.UTF_8));
        }
        void write(String line) throws IOException { out.write(line); out.write("\r\n"); out.flush(); }
        void command(String line,int expected,int... alternatives) throws IOException { write(line); expect(expected,alternatives); }
        void expect(int expected,int... alternatives) throws IOException {
            String line; int code=-1;
            do {
                line=in.readLine();
                if(line==null) throw new IOException("SMTP server closed the connection");
                if(line.length()>=3) try { code=Integer.parseInt(line.substring(0,3)); } catch(NumberFormatException ignored) { }
            } while(line.length()>3 && line.charAt(3)=='-');
            if(code!=expected) { for(int alt:alternatives) if(code==alt) return; throw new IOException("SMTP server rejected the request (code "+code+")"); }
        }
    }
}
