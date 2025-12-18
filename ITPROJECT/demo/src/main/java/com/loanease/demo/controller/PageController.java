package com.loanease.demo.controller;

import com.loanease.demo.model.Loan;
import com.loanease.demo.model.User;
import com.loanease.demo.service.LoanService;
import com.loanease.demo.service.UserService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.view.RedirectView;

import jakarta.servlet.http.HttpSession;
import java.security.Principal;
import java.util.Optional;


@Controller
public class PageController {

    @Autowired
    private UserService userService;

    @Autowired
    private LoanService loanService;

    // ================= PUBLIC PAGES =================
    @GetMapping("/")
    public String home() {
        return "index";
    }

    @GetMapping("/login")
    public String loginPage(Model model) {
        model.addAttribute("user", new User());
        return "login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("user", new User());
        return "register";
    }

    // ================= LOAN REQUEST =================
    @GetMapping("/loan-request")
    public String loanRequest(Model model, Principal principal) {
        if (principal == null) return "redirect:/login";

        User user = userService.getUserByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        model.addAttribute("user", user);
        model.addAttribute("loan", new Loan());
        return "loan-request";
    }

    @PostMapping("/loan-apply")
    public String applyLoan(@RequestParam Double amount,
                            @RequestParam Double interestRate,
                            @RequestParam Integer termMonths,
                            @RequestParam String purpose,
                            Principal principal) {

        if (principal == null) return "redirect:/login";

        User user = userService.getUserByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        loanService.applyForLoan(user.getId(), amount, interestRate, termMonths, purpose);
        return "redirect:/dashboard";
    }

    // ================= PAYMENTS =================
    @GetMapping("/payment")
    public String paymentPage(Model model, Principal principal) {
        if (principal == null) return "redirect:/login";

        User user = userService.getUserByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        model.addAttribute("user", user);
        model.addAttribute("loans", loanService.getLoansByUser(user.getId()));

        return "pay-loan";
    }

    @PostMapping("/make-payment")
    public String makePayment(@RequestParam Long loanId,
                              @RequestParam Double amount,
                              Principal principal) {

        if (principal == null) return "redirect:/login";

        User user = userService.getUserByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        Loan loan = loanService.getLoanById(loanId)
                .orElseThrow(() -> new RuntimeException("Loan not found"));

        if ("ADMIN".equals(user.getRole())) {
            throw new RuntimeException("Admins cannot make payments");
        }

        if (!loan.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Unauthorized");
        }

        loanService.makePayment(loanId, amount);
        return "redirect:/loans";
    }

    // ================= DASHBOARD =================
    @GetMapping("/dashboard")
    public String dashboard(Model model, Principal principal) {
        if (principal == null) return "redirect:/login";

        User user = userService.getUserByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        model.addAttribute("user", user);

        if ("ADMIN".equals(user.getRole())) {
            model.addAttribute("loans", loanService.getAllLoans());
        } else {
            model.addAttribute("loans", loanService.getLoansByUser(user.getId()));
        }

        return "dashboard";
    }

    @GetMapping("/loans")
    public String loansPage(Model model, Principal principal) {
        if (principal == null) return "redirect:/login";

        User user = userService.getUserByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        model.addAttribute("user", user);
        model.addAttribute("loans", loanService.getLoansByUser(user.getId()));

        // Optional stats
        model.addAttribute("activeLoans",
                loanService.getLoansByUser(user.getId())
                        .stream()
                        .filter(l -> "APPROVED".equals(l.getStatus()))
                        .count());

        double totalBorrowed = loanService.getLoansByUser(user.getId())
                .stream().mapToDouble(Loan::getAmount).sum();
        double totalPaid = loanService.getLoansByUser(user.getId())
                .stream().mapToDouble(l -> l.getAmount() - l.getRemainingAmount()).sum();

        model.addAttribute("totalBorrowed", totalBorrowed);
        model.addAttribute("totalPaid", totalPaid);

        return "loans";
    }

    // ================= LOAN DETAILS =================
   @GetMapping("/loan-details/{id}")
public String loanDetails(@PathVariable Long id,
                          Model model,
                          Principal principal) {

    if (principal == null) return "redirect:/login";

    User user = userService.getUserByUsername(principal.getName())
            .orElseThrow(() -> new RuntimeException("User not found"));

    Loan loan = loanService.getLoanById(id)
            .orElseThrow(() -> new RuntimeException("Loan not found"));

    // Security check
    if (!user.getRole().equals("ADMIN") &&
        !loan.getUser().getId().equals(user.getId())) {
        throw new RuntimeException("Unauthorized");
    }

    model.addAttribute("user", user);
    model.addAttribute("loan", loan);

    return "loan-details";
}

    // ================= REGISTRATION =================
    @PostMapping("/register")
    public String register(@ModelAttribute User user, Model model) {
        try {
            userService.registerUser(user);
            model.addAttribute("success", "Registration successful! Please login.");
            return "login";
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
            return "register";
        }
    }

    // ================= PROFILE =================
    @GetMapping("/profile")
    public String editProfile(Model model, Principal principal) {
        if (principal == null) return "redirect:/login";

        User user = userService.getUserByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        model.addAttribute("user", user);
        return "edit-profile";
    }

    @PostMapping("/profile/update")
    public String updateProfile(@RequestParam String fullName,
                                @RequestParam String email,
                                @RequestParam(required = false) String phone,
                                @RequestParam(required = false) String address,
                                Principal principal,
                                Model model) {

        if (principal == null) return "redirect:/login";

        User user = userService.getUserByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        try {
            user.setFullName(fullName);
            user.setEmail(email);
            user.setPhone(phone);
            user.setAddress(address);

            userService.updateUser(user);

            model.addAttribute("success", "Profile updated successfully!");
        } catch (Exception e) {
            model.addAttribute("error", "Failed to update profile: " + e.getMessage());
        }

        model.addAttribute("user", user);
        return "edit-profile";
    }

    // ================= LOGOUT =================
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }

    // ================= ADMIN ACTIONS =================
   @PostMapping("/loans/approve")
public RedirectView approveLoan(@RequestParam Long loanId, Principal principal, RedirectAttributes redirectAttributes) {

    if (principal == null) {
        redirectAttributes.addFlashAttribute("error", "Please login first.");
        return new RedirectView("/login");
    }

    User user = userService.getUserByUsername(principal.getName())
            .orElseThrow(() -> new RuntimeException("User not found"));

    if (!"ADMIN".equals(user.getRole())) {
        redirectAttributes.addFlashAttribute("error", "Unauthorized: Only admins can approve loans.");
        return new RedirectView("/dashboard");
    }

    Loan loan = loanService.getLoanById(loanId)
            .orElseThrow(() -> new RuntimeException("Loan not found"));

    if (!"PENDING".equals(loan.getStatus())) {
        redirectAttributes.addFlashAttribute("error", "Only pending loans can be approved.");
        return new RedirectView("/dashboard");
    }

    loanService.approveLoan(loanId);

    redirectAttributes.addFlashAttribute("success", "Loan approved successfully!");
    return new RedirectView("/loan-details/" + loanId);
}



    @PostMapping("/loans/reject")
    public String rejectLoan(@RequestParam Long loanId, Principal principal, RedirectAttributes redirectAttributes) {
        if (principal == null) return "redirect:/login";

        User user = userService.getUserByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!"ADMIN".equals(user.getRole())) {
            redirectAttributes.addFlashAttribute("error", "Unauthorized: Only admins can reject loans");
            return "redirect:/dashboard";
        }

        try {
            loanService.rejectLoan(loanId);
            redirectAttributes.addFlashAttribute("success", "Loan rejected successfully");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/dashboard";
    }

    @GetMapping("/admin-dashboard")
    public String adminDashboard(Model model, Principal principal) {
        User user = userService.getUserByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!"ADMIN".equals(user.getRole())) {
            return "redirect:/login";
        }

        model.addAttribute("loans", loanService.getAllLoans());
        return "admin-dashboard";
    }

@PostMapping("/loans/delete")
public String deleteLoan(@RequestParam Long loanId, 
                         Principal principal,
                         RedirectAttributes redirectAttributes) {

    if (principal == null) return "redirect:/login";

    User user = userService.getUserByUsername(principal.getName())
            .orElseThrow(() -> new RuntimeException("User not found"));

    Optional<Loan> optionalLoan = loanService.getLoanById(loanId);

    if (optionalLoan.isEmpty()) {
        redirectAttributes.addFlashAttribute("error", "Loan not found.");
        return "redirect:/dashboard";
    }

    Loan loan = optionalLoan.get();

    // Admin can delete any loan, regular user only PAID loans
    if (!"ADMIN".equals(user.getRole()) && !"PAID".equals(loan.getStatus())) {
        redirectAttributes.addFlashAttribute("error", "Only paid loans can be deleted.");
        return "redirect:/dashboard";
    }

    loanService.deleteLoanById(loanId);
    redirectAttributes.addFlashAttribute("success", "Loan deleted successfully.");
    return "redirect:/dashboard";
}

}
