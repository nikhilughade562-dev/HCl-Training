import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import java.util.stream.Collectors;

public class HospitalAppointmentApp {

    record Doctor(int id, String name, String specialization, int fee) {}

    record Patient(int id, String name, int age, String phone) {}

    record Appointment(
            int id,
            int patientId,
            String patientName,
            int doctorId,
            String doctorName,
            LocalDate date,
            LocalTime time,
            int fee,
            AppointmentStatus status
    ) {
        Appointment withStatus(AppointmentStatus newStatus) {
            return new Appointment(id, patientId, patientName, doctorId, doctorName, date, time, fee, newStatus);
        }
    }

    
    sealed interface AppointmentStatus permits AppointmentStatus.Booked, AppointmentStatus.Cancelled {
        record Booked() implements AppointmentStatus {
            @Override
            public String toString() { return "BOOKED"; }
        }
        record Cancelled() implements AppointmentStatus {
            @Override
            public String toString() { return "CANCELLED"; }
        }
    }

    private static final List<Doctor> DOCTORS = List.of(
            new Doctor(101, "Dr. Amit", "Cardiologist", 800),
            new Doctor(102, "Dr. Priya", "Dermatologist", 600),
            new Doctor(103, "Dr. Rahul", "Neurologist", 1000),
            new Doctor(104, "Dr. Neha", "Dentist", 500),
            new Doctor(105, "Dr. Karan", "Orthopedic", 700)
    );

    private static final Map<Integer, Patient> PATIENTS = Map.of(
            201, new Patient(201, "Rahul", 28, "9876543210"),
            202, new Patient(202, "Ananya", 34, "9876543211"),
            203, new Patient(203, "Vikram", 45, "9876543212"),
            204, new Patient(204, "Sneha", 22, "9876543213")
    );

    private static final List<Appointment> APPOINTMENTS = new ArrayList<>();
    private static int nextAppointmentId = 5001;

    
    private static final Predicate<Doctor> FEE_ABOVE_600 = d -> d.fee() > 600;
    private static final Function<Doctor, String> DOCTOR_SUMMARY = Doctor::toString;
    private static final Consumer<Doctor> PRINT_DOCTOR = d ->
            System.out.printf("ID: %d | %-10s | %-13s | Rs.%d%n", d.id(), d.name(), d.specialization(), d.fee());
    private static final Supplier<String> MENU_SUPPLIER = () -> """
            
            HOSPITAL APPOINTMENT MANAGEMENT
            ======
            1. Display All Doctors
            2. Search Doctor By Specialization
            3. Search Patient By ID
            ===
            ======
            4. Book Appointment
            5. Display All Appointments
            6. Search Appointment By ID
            7. Cancel Appointment
            8. Display Today's Appointments
            9. Generate Hospital Report
            10. Generate Async Report
            11. Exit
            Enter Your Choice:""";

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            boolean running = true;
            while (running) {
                System.out.print(MENU_SUPPLIER.get() + " ");
                String input = scanner.nextLine().strip();
                if (input.isBlank()) {
                    System.out.println("Please enter a valid option.");
                    continue;
                }

                int choice;
                try {
                    choice = Integer.parseInt(input);
                } catch (NumberFormatException e) {
                    System.out.println("Invalid input. Enter a number from 1 to 11.");
                    continue;
                }
                running = switch (choice) {
                    case 1 -> { displayAllDoctors(); yield true; }
                    case 2 -> { searchDoctorBySpecialization(scanner); yield true; }
                    case 3 -> { searchPatientById(scanner); yield true; }
                    case 4 -> { bookAppointment(scanner); yield true; }
                    case 5 -> { displayAllAppointments(); yield true; }
                    case 6 -> { searchAppointmentById(scanner); yield true; }
                    case 7 -> { cancelAppointment(scanner); yield true; }
                    case 8 -> { displayTodaysAppointments(); yield true; }
                    case 9 -> { generateHospitalReport(); yield true; }
                    case 10 -> { generateAsyncReport(); yield true; }
                    case 11 -> { System.out.println("Exiting system. Goodbye!"); yield false; }
                    default -> { System.out.println("Invalid choice. Please select 1 to 11."); yield true; }
                };
            }
        }
    }


    private static void displayAllDoctors() {
        System.out.println("--- ALL DOCTORS ---");
        DOCTORS.stream()
                .sorted(Comparator.comparingInt(Doctor::fee))
                .forEach(PRINT_DOCTOR);

        System.out.println("--- DOCTORS WITH FEE > Rs.600 ---");
        DOCTORS.stream()
                .filter(FEE_ABOVE_600)
                .map(DOCTOR_SUMMARY)
                .forEach(System.out::println);
    }

    private static void searchDoctorBySpecialization(Scanner scanner) {
        System.out.print("Enter Specialization: ");
        String spec = scanner.nextLine().strip();
        if (spec.isBlank()) {
            System.out.println("Specialization cannot be empty.");
            return;
        }

        var matches = DOCTORS.stream()
                .filter(d -> d.specialization().equalsIgnoreCase(spec))
                .toList();

        if (matches.isEmpty()) {
            System.out.println("No doctors found for specialization: " + spec);
        } else {
            matches.forEach(PRINT_DOCTOR);
        }
    }

    private static void searchPatientById(Scanner scanner) {
        System.out.print("Enter Patient ID: ");
        Optional<Integer> idOpt = parseIntOptional(scanner.nextLine());
        Optional<Patient> patientOpt = idOpt.flatMap(id -> Optional.ofNullable(PATIENTS.get(id)));

        patientOpt.ifPresentOrElse(
                p -> System.out.printf("Patient Found -> ID: %d | Name: %s | Age: %d | Phone: %s%n",
                        p.id(), p.name(), p.age(), p.phone()),
                () -> System.out.println("Patient not found.")
        );
    }


    private static void bookAppointment(Scanner scanner) {
        System.out.println("========== BOOK APPOINTMENT ==========");
        System.out.print("Enter Patient ID: ");
        Optional<Patient> patientOpt = parseIntOptional(scanner.nextLine())
                .flatMap(id -> Optional.ofNullable(PATIENTS.get(id)));

        if (patientOpt.isEmpty()) {
            System.out.println("Invalid Patient ID.");
            return;
        }

        System.out.print("Enter Doctor ID: ");
        Optional<Doctor> doctorOpt = parseIntOptional(scanner.nextLine())
                .flatMap(id -> DOCTORS.stream().filter(d -> d.id() == id).findFirst());

        if (doctorOpt.isEmpty()) {
            System.out.println("Invalid Doctor ID.");
            return;
        }

        System.out.print("Enter Date (YYYY-MM-DD): ");
        String dateStr = scanner.nextLine().strip();
        System.out.print("Enter Time (HH:mm, e.g. 10:30): ");
        String timeStr = scanner.nextLine().strip();

        if (dateStr.isBlank() || timeStr.isBlank()) {
            System.out.println("Date and time cannot be blank.");
            return;
        }

        LocalDate date;
        LocalTime time;
        try {
            date = LocalDate.parse(dateStr);
            time = LocalTime.parse(timeStr);
        } catch (Exception e) {
            System.out.println("Invalid date or time format.");
            return;
        }

        Doctor doctor = doctorOpt.get();
        Patient patient = patientOpt.get();

        boolean duplicate = APPOINTMENTS.stream().anyMatch(a ->
                a.doctorId() == doctor.id()
                        && a.date().equals(date)
                        && a.time().equals(time)
                        && isBooked(a.status())
        );

        if (duplicate) {
            System.out.println("Doctor already has a booked appointment at this date and time.");
            return;
        }

        var appointment = new Appointment(
                nextAppointmentId++,
                patient.id(),
                patient.name(),
                doctor.id(),
                doctor.name(),
                date,
                time,
                doctor.fee(),
                new AppointmentStatus.Booked()
        );
        APPOINTMENTS.add(appointment);

        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("dd-MM-yyyy");
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("hh:mm a");

        System.out.println("========== CONFIRMATION ==========");
        System.out.println("Appointment ID: " + appointment.id());
        System.out.println("Patient Name: " + appointment.patientName());
        System.out.println("Doctor Name: " + appointment.doctorName());
        System.out.println("Appointment: " + appointment.date().format(dateFmt));
        System.out.println("Time         : " + appointment.time().format(timeFmt));
        System.out.println("Consultation Fee: Rs." + appointment.fee());
        System.out.println("Status : " + appointment.status());
        System.out.println("Appointment booked successfully!");
    }

    private static void displayAllAppointments() {
        System.out.println("-- ALL APPOINTMENTS ---");
        if (APPOINTMENTS.isEmpty()) {
            System.out.println("No appointments found.");
            return;
        }
        APPOINTMENTS.forEach(HospitalAppointmentApp::printAppointment);
    }

    private static void searchAppointmentById(Scanner scanner) {
        System.out.print("Enter Appointment ID: ");
        Optional<Appointment> apptOpt = parseIntOptional(scanner.nextLine())
                .flatMap(id -> APPOINTMENTS.stream().filter(a -> a.id() == id).findFirst());

        apptOpt.ifPresentOrElse(
                HospitalAppointmentApp::printAppointment,
                () -> System.out.println("Appointment not found.")
        );
    }

    private static void cancelAppointment(Scanner scanner) {
        System.out.print("Enter Appointment ID to cancel: ");
        Optional<Integer> idOpt = parseIntOptional(scanner.nextLine());
        if (idOpt.isEmpty()) {
            System.out.println("Invalid Appointment ID.");
            return;
        }

        int targetId = idOpt.get();
        for (int i = 0; i < APPOINTMENTS.size(); i++) {
            Appointment current = APPOINTMENTS.get(i);
            if (current.id() == targetId) {
                if (!isBooked(current.status())) {
                    System.out.println("Appointment is already cancelled.");
                    return;
                }
                APPOINTMENTS.set(i, current.withStatus(new AppointmentStatus.Cancelled()));
                System.out.println("Appointment " + targetId + " cancelled successfully.");
                return;
            }
        }
        System.out.println("Appointment not found.");
    }

    private static void displayTodaysAppointments() {
        LocalDate today = LocalDate.now();
        System.out.println("--- TODAY'S APPOINTMENTS (" + today + ") ---");
        var todays = APPOINTMENTS.stream()
                .filter(a -> a.date().equals(today))
                .toList();

        if (todays.isEmpty()) {
            System.out.println("No appointments scheduled for today.");
        } else {
            todays.forEach(HospitalAppointmentApp::printAppointment);
        }
    }

    private static void generateHospitalReport() {
        ReportStats stats = calculateStats();
        int revenue = calculateRevenue();
        printReport(stats, revenue);
    }

    private static void generateAsyncReport() {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Callable<ReportStats> statsTask = HospitalAppointmentApp::calculateStats;
            Callable<Integer> revenueTask = HospitalAppointmentApp::calculateRevenue;

            Future<ReportStats> statsFuture = executor.submit(statsTask);
            Future<Integer> revenueFuture = executor.submit(revenueTask);

            CompletableFuture<ReportStats> statsCf = CompletableFuture.supplyAsync(() -> {
                try {
                    return statsFuture.get();
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });

            CompletableFuture<Integer> revenueCf = CompletableFuture.supplyAsync(() -> {
                try {
                    return revenueFuture.get();
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });

            statsCf.thenCombine(revenueCf, (stats, revenue) -> new CombinedReport(stats, revenue))
                    .thenApply(combined -> {
                        printReport(combined.stats(), combined.revenue());
                        return "DONE";
                    })
                    .thenAccept(status -> System.out.println("Async pipeline status: " + status))
                    .join();
        } finally {
            executor.shutdown();
        }
    }

    private record ReportStats(
            long total,
            long booked,
            long cancelled,
            Optional<String> topDoctor,
            Map<String, Long> byDoctor
    ) {}

    private record CombinedReport(ReportStats stats, int revenue) {}

    private static ReportStats calculateStats() {
        long total = APPOINTMENTS.size();
        long booked = APPOINTMENTS.stream().filter(a -> isBooked(a.status())).count();
        long cancelled = APPOINTMENTS.stream().filter(a -> !isBooked(a.status())).count();

        Map<String, Long> byDoctor = APPOINTMENTS.stream()
                .collect(Collectors.groupingBy(Appointment::doctorName, Collectors.counting()));

        Optional<String> topDoctor = byDoctor.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey);

        return new ReportStats(total, booked, cancelled, topDoctor, byDoctor);
    }

    private static int calculateRevenue() {
        return APPOINTMENTS.stream()
                .filter(a -> isBooked(a.status()))
                .mapToInt(Appointment::fee)
                .sum();
    }

    private static void printReport(ReportStats stats, int revenue) {
        System.out.println("========== HOSPITAL REPORT ==========");
        System.out.println("Total Appointments: " + stats.total());
        System.out.println("Booked Appointments : " + stats.booked());
        System.out.println("Cancelled           : " + stats.cancelled());
        System.out.println("Total Revenue       : Rs." + revenue);
        System.out.println("Top Doctor          : " + stats.topDoctor().orElse("N/A"));
        System.out.println("Doctor Wise Appointments:");
        if (stats.byDoctor().isEmpty()) {
            System.out.println("No appointments recorded.");
        } else {
            stats.byDoctor().forEach((doc, count) -> System.out.println(doc + " : " + count));
        }
        System.out.println("Report Generated Successfully!");
    }

    // Pattern matching on sealed interface (Module 2)
    private static boolean isBooked(AppointmentStatus status) {
    return status instanceof AppointmentStatus.Booked;
}

    private static Optional<Integer> parseIntOptional(String raw) {
        String cleaned = raw == null ? "" : raw.strip();
        if (cleaned.isBlank()) return Optional.empty();
        try {
            return Optional.of(Integer.parseInt(cleaned));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private static void printAppointment(Appointment a) {
        System.out.printf("ID: %d | Patient: %s (%d) | Doctor: %s (%d) | Date: %s | Time: %s | Fee: Rs.%d | Status: %s%n",
                a.id(), a.patientName(), a.patientId(), a.doctorName(), a.doctorId(),
                a.date(), a.time(), a.fee(), a.status());
    }
}