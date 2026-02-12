package service.impl;

import domain.Account;
import domain.Customer;
import domain.Transaction;
import domain.Type;
import exceptions.AccountNotFoundException;
import exceptions.InsufficientFundsException;
import exceptions.ValidationException;
import repository.AccountRepository;
import repository.CustomerRespository;
import repository.TransactionRepository;
import service.BankService;
import util.Validation;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class BankServiceImpl implements BankService
{
    private final AccountRepository accountRepository = new AccountRepository();
    private final TransactionRepository transactionRepository = new TransactionRepository();
    private final CustomerRespository customerRespository = new CustomerRespository();

    private final Validation<String> validateName=name->{
        if(name == null || name.isBlank()) throw new ValidationException("Name is required");
    };

    private final Validation<String> validateEmail = email -> {
        if(email == null || !email.contains("@")) throw new ValidationException("Email is required");
    };

    private final Validation<String> validateType = type -> {
        if(type == null ||
                !(type.equalsIgnoreCase("SAVINGS") || type.equalsIgnoreCase("CURRENT")))
                throw new ValidationException("Account Type must be SAVING or CURRENT");
    };
    private final Validation<Double> validateAmountPositive = amount -> {
        if(amount == null || amount < 0 )
            throw new ValidationException("Please Enter Valid amount");
    };

    @Override
    public String openAccount(String name, String email, String accountType) {
        validateName.validate(name);
        validateEmail.validate(email);
        validateType.validate(accountType);


        String customerId = UUID.randomUUID().toString();

//        Create Customer
        Customer c=new Customer(customerId,name,email);
        customerRespository.save(c);

//        CHANGE LATER --> 10 + 1 = AC000011
//        String accountNumber = UUID.randomUUID().toString();
        String accountNumber = getAccountNumber();
        Account account = new Account(accountNumber,customerId,(double)0,accountType);
        accountRepository.save(account);
        return accountNumber;
    }

    @Override
    public List<Account> listAccounts() {
        return accountRepository.findAll().stream()
                .sorted(Comparator.comparing(Account::getAccountNumber))
                .collect(Collectors.toList());
    }

    @Override
    public void deposit(String accountNumber, Double amount, String note) {
        validateAmountPositive.validate(amount);
        Account account = accountRepository.findByNumber(accountNumber)
                .orElseThrow(()->new AccountNotFoundException("Account not found: "+accountNumber));
        account.setBalance(account.getBalance() + amount);
        // ✅ સાચું
        Transaction transaction = new Transaction(
                UUID.randomUUID().toString(),         // id
                Type.DEPOSIT,                        // type
                account.getAccountNumber(),           // account number
                amount,
                LocalDateTime.now(),
                note
        );
        transactionRepository.add(transaction);
    }

    @Override
    public void withdraw(String accountNumber, Double amount, String note) {
        validateAmountPositive.validate(amount);
        Account account = accountRepository.findByNumber(accountNumber)
                .orElseThrow(()->new AccountNotFoundException("Account not found: "+accountNumber));
        if(account.getBalance().compareTo(amount) < 0)
            throw new InsufficientFundsException("Insufficient Balance");

        account.setBalance(account.getBalance() - amount);

        Transaction transaction = new Transaction(
                UUID.randomUUID().toString(),
                Type.WITHDRAW,
                account.getAccountNumber(),
                amount,
                LocalDateTime.now(),
                note
        );
        transactionRepository.add(transaction);
    }

    @Override
    public void transfer(String fromAcc, String toAcc, Double amount, String note) {
        validateAmountPositive.validate(amount);
        if(fromAcc.equals(toAcc))
            throw new ValidationException("Cannot transfer to your own account ");
        Account from = accountRepository.findByNumber(fromAcc)
                .orElseThrow(()->new AccountNotFoundException("Account not found: "+fromAcc));
        Account to = accountRepository.findByNumber(toAcc)
                .orElseThrow(()->new AccountNotFoundException("Account not found: "+toAcc));
        if(from.getBalance().compareTo(amount) < 0)
            throw new InsufficientFundsException("Insufficient Balance");

        from.setBalance(from.getBalance() - amount);
        to.setBalance(to.getBalance() + amount);

        Transaction fromTransaction = new Transaction(
                UUID.randomUUID().toString(),
                Type.TRANSFER_OUT,
                from.getAccountNumber(),
                amount,
                LocalDateTime.now(),
                note
        );

        transactionRepository.add(fromTransaction);

        Transaction toTransaction = new Transaction(
                UUID.randomUUID().toString(),
                Type.TRANSFER_IN,
                to.getAccountNumber(),
                amount,
                LocalDateTime.now(),
                note
        );
        transactionRepository.add(toTransaction);
    }

    @Override
    public List<Transaction> getStatement(String account) {
        return transactionRepository.findByAccount(account).stream()
                .sorted(Comparator.comparing(Transaction::getTimestamp))
                .collect(Collectors.toList());
    }

    @Override
    public List<Account> searchAccountByCustomerName(String q) {
        String query = (q == null) ? "" : q.toLowerCase();
        List<Account> result = new ArrayList<>();

        // બધા customers પર loop
        for (Customer c : customerRespository.findAll()) {
            // નામ query સાથે મેળ ખાય છે કે નહીં તે તપાસો
            if (c.getName() != null && c.getName().toLowerCase().contains(query)) {
                // તે customerના બધા accounts મેળવો
                List<Account> accounts = accountRepository.findByCustomerId(c.getId());
                result.addAll(accounts);
            }
        }

        // Account Number પ્રમાણે sort કરો
        result.sort(Comparator.comparing(Account::getAccountNumber));

//        result.sort(Comparator.comparing(Account::getAccountNumber));
//        return customerRespository.findAll().stream()
//                .filter(c -> c.getName().toLowerCase().contains(query))
//                .flatMap(c -> accountRepository.findByCustomerId(c.getId()).stream())
//                .sorted(Comparator.comparing(Account::getAccountNumber))
//                .collect(Collectors.toList());
        return result;
    }

    private String getAccountNumber() {
        int size = accountRepository.findAll().size()+1;
        return String.format("AC%06d",size);

    }
}
