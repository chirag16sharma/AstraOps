package main;

import com.sun.net.httpserver.*;
import model.*;
import service.*;
import util.*;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;

public class WebServerApp {
    private final HospitalManager manager = new HospitalManager();
    private final BillingService billing = new BillingService();
    public static void main(String[] args) throws Exception {
        WebServerApp app = new WebServerApp(); HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/api/patients", app::patients); server.createContext("/api/doctors", app::doctors);
        server.createContext("/api/appointments", app::appointments); server.createContext("/api/bills", app::bills);
        server.createContext("/", app::staticFiles); server.setExecutor(null); server.start();
        System.out.println("Hospital Management System running at http://localhost:8080");
    }
    private interface Work { void run(HttpExchange ex) throws Exception; }
    private void guarded(HttpExchange ex, Work work) {
        try { work.run(ex); }
        catch (IllegalArgumentException e) { try { HttpHelper.json(ex, 400, JsonHelper.error(e.getMessage())); } catch (IOException ignored) { } }
        catch (SecurityException e) { try { HttpHelper.json(ex, 403, JsonHelper.error(e.getMessage())); } catch (IOException ignored) { } }
        catch (Exception e) { e.printStackTrace(); try { HttpHelper.json(ex, 500, JsonHelper.error("Internal server error")); } catch (IOException ignored) { } }
        finally { ex.close(); }
    }
    private Map<String,String> form(HttpExchange ex) throws IOException { return HttpHelper.parseRequest(ex); }
    private void method(HttpExchange ex, String expected) { if (!expected.equals(ex.getRequestMethod())) throw new IllegalArgumentException("Method not allowed"); }
    private void patients(HttpExchange ex) { guarded(ex, x -> {
        String path = x.getRequestURI().getPath();
        if ("GET".equals(x.getRequestMethod())) HttpHelper.json(x, 200, JsonHelper.patientsToJson(manager.getAllPatients()));
        else if ("POST".equals(x.getRequestMethod()) && path.matches("/api/patients/(allot|respond|complete)")) {
            Map<String,String> f=form(x); String id=required(f,"patientId"); Patient patient;
            if (path.endsWith("/allot")) patient=manager.allotPatient(id,required(f,"doctorId"));
            else if (path.endsWith("/respond")) patient=manager.respondPatient(id,required(f,"doctorId"),required(f,"action").toUpperCase(Locale.ROOT));
            else { patient=manager.completeAssignedPatient(id,required(f,"doctorId"),f.get("appointmentId")); if(patient==null){HttpHelper.json(x,404,JsonHelper.error("Patient not found"));return;} }
            HttpHelper.json(x,200,JsonHelper.patientToJson(patient));
        }
        else { method(x,"POST"); Map<String,String> f=form(x); String action=f.getOrDefault("action","create");
            if ("create".equals(action)) {
                String email=validEmail(required(f,"email"));
                Patient patient=new Patient(required(f,"id"), required(f,"name"), integer(f,"age"), required(f,"contact"), f.getOrDefault("ailment",""), f.getOrDefault("gender",""));
                patient.setEmail(email); manager.registerPatient(patient,f.get("doctorId"),f.get("appointmentDate"),f.get("appointmentTime"));
            }
            else if ("complete".equals(action)) throw new IllegalArgumentException("Completion requires the assigned doctor and accepted status");
            else if ("discharge".equals(action)) manager.dischargePatient(required(f,"id"));
            else if ("setEmail".equals(action)) manager.setPatientEmail(required(f,"id"),validEmail(required(f,"email")));
            else throw new IllegalArgumentException("Unknown patient action");
            HttpHelper.json(x,200,JsonHelper.status("ok"));
        }
    }); }
    private void doctors(HttpExchange ex) { guarded(ex, x -> {
        if ("GET".equals(x.getRequestMethod())) HttpHelper.json(x,200,JsonHelper.doctorsToJson(manager.getAllDoctors()));
        else { method(x,"POST"); Map<String,String> f=form(x); String action=f.getOrDefault("action","create");
            if ("create".equals(action)) manager.addDoctor(new Doctor(required(f,"id"),required(f,"name"),integer(f,"age"),required(f,"contact"),required(f,"specialization"),decimal(f,"consultationFee")));
            else if ("toggle".equals(action)) manager.toggleDoctorAvailability(required(f,"id")); else throw new IllegalArgumentException("Unknown doctor action");
            HttpHelper.json(x,200,JsonHelper.status("ok"));
        }
    }); }
    private void appointments(HttpExchange ex) { guarded(ex, x -> {
        if ("GET".equals(x.getRequestMethod())) HttpHelper.json(x,200,JsonHelper.appointmentsToJson(manager.getAllAppointments()));
        else { method(x,"POST"); Map<String,String> f=form(x); String action=f.getOrDefault("action","create");
            if ("complete".equals(action)) manager.completeAppointment(required(f,"id"));
            else if ("reschedule".equals(action)) manager.rescheduleAppointment(required(f,"appointmentId"),required(f,"doctorId"),required(f,"date"),required(f,"time"));
            else manager.bookAppointment(required(f,"patientId"),required(f,"doctorId"),required(f,"date"),f.get("time"));
            HttpHelper.json(x,200,JsonHelper.status("ok"));
        }
    }); }
    private void bills(HttpExchange ex) { guarded(ex, x -> {
        if ("GET".equals(x.getRequestMethod())) HttpHelper.json(x,200,JsonHelper.billsToJson(manager.getAllBills()));
        else { method(x,"POST"); Map<String,String> f=form(x); Patient p=manager.getPatient(required(f,"patientId"));
            Doctor doctor=p==null||p.getAssignedDoctorId()==null?null:manager.getDoctor(p.getAssignedDoctorId());
            Bill b=billing.generateBill(p,doctor,decimal(f,"medicineCost"),integer(f,"roomDays"));
            boolean sent=false; String emailMessage;
            if (p.getEmail().isEmpty()) emailMessage="Bill generated, but this patient has no email on file.";
            else {
                try { EmailService.sendBill(p,b); sent=true; emailMessage="Bill generated and emailed to the registered patient."; }
                catch (IOException e) { emailMessage="Bill generated, but email delivery failed: "+e.getMessage(); }
            }
            HttpHelper.json(x,200,"{\"status\":\"ok\",\"billId\":\""+JsonHelper.escape(b.getBillId())+"\",\"emailSent\":"+sent+",\"message\":\""+JsonHelper.escape(emailMessage)+"\"}");
        }
    }); }
    private static String required(Map<String,String> f,String key) { String s=f.get(key); if (HospitalManager.blank(s)) throw new IllegalArgumentException(key+" is required"); return s.trim(); }
    private static String validEmail(String email) { String value=email.trim(); if (!value.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) throw new IllegalArgumentException("Enter a valid patient email address"); return value; }
    private static int integer(Map<String,String> f,String key) { try { return Integer.parseInt(required(f,key)); } catch(NumberFormatException e) { throw new IllegalArgumentException(key+" must be a whole number"); } }
    private static double decimal(Map<String,String> f,String key) { try { return Double.parseDouble(required(f,key)); } catch(NumberFormatException e) { throw new IllegalArgumentException(key+" must be a number"); } }
    private void staticFiles(HttpExchange ex) { guarded(ex, x -> {
        if (!"GET".equals(x.getRequestMethod()) && !"HEAD".equals(x.getRequestMethod())) { HttpHelper.send(x,405,"Method not allowed","text/plain; charset=UTF-8"); return; }
        String raw=x.getRequestURI().getPath();
        String clean=raw.equals("/")?"index.html":raw.equals("/doctor")?"doctor.html":raw.substring(1);
        Path root=Paths.get("web").toAbsolutePath().normalize(); Path file=root.resolve(clean).normalize();
        if (!file.startsWith(root)) { HttpHelper.send(x,403,"Forbidden","text/plain; charset=UTF-8"); return; }
        if (!Files.isRegularFile(file)) { HttpHelper.send(x,404,"Not found","text/plain; charset=UTF-8"); return; }
        String type=Files.probeContentType(file); if(type==null) type="application/octet-stream";
        byte[] bytes=Files.readAllBytes(file); x.getResponseHeaders().set("Content-Type",type+ (type.startsWith("text/")?"; charset=UTF-8":""));
        x.getResponseHeaders().set("X-Content-Type-Options","nosniff");
        if("HEAD".equals(x.getRequestMethod())) x.sendResponseHeaders(200,-1); else { x.sendResponseHeaders(200,bytes.length); x.getResponseBody().write(bytes); }
    }); }
}


