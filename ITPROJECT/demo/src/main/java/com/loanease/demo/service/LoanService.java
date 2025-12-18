package com.loanease.demo.service;

import com.loanease.demo.model.Loan;
import com.loanease.demo.model.User;
import com.loanease.demo.repository.LoanRepository;
import com.loanease.demo.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class LoanService {
    
    @Autowired
    private LoanRepository loanRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private UserService userService;
    
    // Apply for loan
    public Loan applyForLoan(Long userId, Double amount, Double interestRate, 
                           Integer termMonths, String purpose) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        
        // Calculate payments
        double monthlyRate = interestRate / 100 / 12;
        double monthlyPayment = (amount * monthlyRate * Math.pow(1 + monthlyRate, termMonths)) 
                              / (Math.pow(1 + monthlyRate, termMonths) - 1);
        double totalAmount = monthlyPayment * termMonths;
        
        Loan loan = new Loan();
        loan.setUser(user);
        loan.setAmount(amount);
        loan.setInterestRate(interestRate);
        loan.setTermMonths(termMonths);
        loan.setMonthlyPayment(monthlyPayment);
        loan.setTotalAmount(totalAmount);
        loan.setRemainingAmount(totalAmount);
        loan.setPurpose(purpose);
        loan.setStatus("PENDING");
        loan.setApplicationDate(LocalDateTime.now());
        
        return loanRepository.save(loan);
    }
    
    // Get loans by user
    public List<Loan> getLoansByUser(Long userId) {
        return loanRepository.findByUserId(userId);
    }
    
    // Get all loans
    public List<Loan> getAllLoans() {
        return loanRepository.findAll();
    }
    
    // Get loans by status
    public List<Loan> getLoansByStatus(String status) {
        return loanRepository.findByStatus(status);
    }
    
    // Get pending loans
    public List<Loan> getPendingLoans() {
        return loanRepository.findByStatus("PENDING");
    }
    
    // Get loan by ID
    public Optional<Loan> getLoanById(Long id) {
        return loanRepository.findById(id);
    }
    
    // Approve loan
    public Loan approveLoan(Long loanId) {
        Loan loan = loanRepository.findById(loanId)
            .orElseThrow(() -> new RuntimeException("Loan not found"));
        
        loan.setStatus("APPROVED");
        loan.setApprovalDate(LocalDateTime.now());
        loan.setDueDate(LocalDateTime.now().plusMonths(loan.getTermMonths()));
        
        // Disburse money to user
        userService.deposit(loan.getUser().getId(), loan.getAmount());
        
        return loanRepository.save(loan);
    }
    
    
    // Make payment
    public Loan makePayment(Long loanId, Double amount) {
        Loan loan = loanRepository.findById(loanId)
            .orElseThrow(() -> new RuntimeException("Loan not found"));
        
        if (!"APPROVED".equals(loan.getStatus())) {
            throw new RuntimeException("Loan is not active");
        }
        
        // Check if user has enough balance
        User user = loan.getUser();
        if (user.getAccountBalance() < amount) {
            throw new RuntimeException("Insufficient balance");
        }
        
        // Withdraw from user
        userService.withdraw(user.getId(), amount);
        
        // Update loan
        double newRemaining = loan.getRemainingAmount() - amount;
        loan.setRemainingAmount(newRemaining);
        
        if (newRemaining <= 0) {
            loan.setStatus("PAID");
        }
        
        return loanRepository.save(loan);
    }


public void approveLoan(Long loanId, User user) {
    if (!"ADMIN".equals(user.getRole())) {
        throw new RuntimeException("Unauthorized: Only admins can approve loans");
    }
    Loan loan = loanRepository.findById(loanId)
        .orElseThrow(() -> new RuntimeException("Loan not found"));
            loan.setStatus("APPROVED");
            loanRepository.save(loan);
}

    public Loan rejectLoan(Long loanId) {
    Loan loan = loanRepository.findById(loanId)
        .orElseThrow(() -> new RuntimeException("Loan not found"));

    if (!"PENDING".equals(loan.getStatus())) {
        throw new RuntimeException("Loan cannot be rejected");
    }

    loan.setStatus("REJECTED");
    return loanRepository.save(loan);
}

    public void deleteLoanById(Long loanId) {
    loanRepository.deleteById(loanId);
}

}