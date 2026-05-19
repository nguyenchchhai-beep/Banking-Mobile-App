package com.bank.izbank.MainScreen;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bank.izbank.Adapters.CreditAdapter;
import com.bank.izbank.Credit.Credit;
import com.bank.izbank.Credit.CustomEventListener;
import com.bank.izbank.R;
import com.bank.izbank.Sign.SignIn;
import com.bank.izbank.UserInfo.BankAccount;
import com.bank.izbank.UserInfo.History;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.parse.FindCallback;
import com.parse.ParseException;
import com.parse.ParseObject;
import com.parse.ParseQuery;
import com.parse.SaveCallback;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import static com.bank.izbank.Sign.SignIn.mainUser;
import static com.parse.Parse.getApplicationContext;

public class CreditFragment extends Fragment {

    private Toolbar toolbarCredit;
    private RecyclerView recyclerViewCredit;
    private ArrayList<Credit> list;
    private CreditAdapter creditAdapter;
    private FloatingActionButton floatingActionButtonCredit;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_2, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        toolbarCredit = view.findViewById(R.id.toolbar_credit);
        toolbarCredit.setTitle("Credit Screen");
        toolbarCredit.setLogo(R.drawable.icon_credit);
        ((AppCompatActivity) getActivity()).setSupportActionBar(toolbarCredit);

        recyclerViewCredit = view.findViewById(R.id.recyclerView_credit);
        recyclerViewCredit.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerViewCredit.setHasFixedSize(true);

        floatingActionButtonCredit = view.findViewById(R.id.floatingActionButton_credit);

        list = mainUser.getCredits();
        setupAdapter();

        floatingActionButtonCredit.setOnClickListener(v -> showFirstStepPopup());
    }

    private void setupAdapter() {
        creditAdapter = new CreditAdapter(getContext(), list);
        creditAdapter.setListener(this::refreshAdapter);
        recyclerViewCredit.setAdapter(creditAdapter);
    }

    private void refreshAdapter() {
        list = mainUser.getCredits();
        setupAdapter();
    }

    private void showFirstStepPopup() {
        AlertDialog.Builder creditPopup = new AlertDialog.Builder(getContext());
        creditPopup.setTitle("Set Credit");

        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.credit_screen_credit_first_step_popup, null);
        creditPopup.setView(dialogView);

        EditText creditAmount = dialogView.findViewById(R.id.editText_credit_amount);
        EditText installment = dialogView.findViewById(R.id.editText_credit_installment);
        TextView interestRate = dialogView.findViewById(R.id.textView_credit_interestRate);
        TextView staticMaxAmount = dialogView.findViewById(R.id.textView_static_credit_max_amount);
        TextView staticMaxInstallment = dialogView.findViewById(R.id.textView_static_credit_max_installment);

        interestRate.setText("Rate: %" + mainUser.getJob().getInterestRate());
        staticMaxAmount.setText(mainUser.getJob().getMaxCreditAmount());
        staticMaxInstallment.setText(mainUser.getJob().getMaxCreditInstallment());

        creditPopup.setNegativeButton("Set", (dialog, i) -> {
            if (!creditAmount.getText().toString().isEmpty() && !installment.getText().toString().isEmpty()) {
                int maxAmount = Integer.parseInt(mainUser.getJob().getMaxCreditAmount());
                int maxInstallment = Integer.parseInt(mainUser.getJob().getMaxCreditInstallment());
                int amount = Integer.parseInt(creditAmount.getText().toString());
                int ins = Integer.parseInt(installment.getText().toString());

                if (amount <= maxAmount && ins <= maxInstallment) {
                    showSecondStepPopup(amount, ins);
                } else {
                    Toast.makeText(getContext(), "Type proper values!", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(getContext(), "Fill all fields!", Toast.LENGTH_SHORT).show();
            }
        });

        creditPopup.create().show();
    }

    private void showSecondStepPopup(int amount, int installment) {
        AlertDialog.Builder secondPopup = new AlertDialog.Builder(getContext());
        secondPopup.setTitle("Check Credit");

        View dialogViewSecond = LayoutInflater.from(getContext()).inflate(R.layout.credit_screen_credit_second_step_popup, null);
        secondPopup.setView(dialogViewSecond);

        int interestRate = Integer.parseInt(mainUser.getJob().getInterestRate());
        int payAmount = amount + ((amount * interestRate * installment) / 1200);

        TextView amountView = dialogViewSecond.findViewById(R.id.textView_taken_amount);
        TextView payAmountView = dialogViewSecond.findViewById(R.id.textView_pay_amount);

        amountView.setText(String.valueOf(amount));
        payAmountView.setText(String.valueOf(payAmount));

        secondPopup.setNegativeButton("Confirm", (dialog, which) -> {
            Credit tempCredit = new Credit(amount, installment, interestRate, payAmount);
            receiveCredit(tempCredit);
        });

        secondPopup.create().show();
    }

    private void receiveCredit(Credit tempCredit) {
        if (mainUser.getBankAccounts().isEmpty()) {
            Toast.makeText(getContext(), "Don't Have Bank Account!", Toast.LENGTH_LONG).show();
            return;
        }

        // Nạp tiền vào tài khoản có số dư cao nhất
        BankAccount richestAccount = null;
        for (BankAccount acc : mainUser.getBankAccounts()) {
            if (richestAccount == null || acc.getCash() > richestAccount.getCash()) {
                richestAccount = acc;
            }
        }

        richestAccount.setCash(richestAccount.getCash() + tempCredit.getAmount());
        updateBankAccount(richestAccount);

        // Thêm vào Parse
        creditToDatabase(tempCredit);
        mainUser.getCredits().add(tempCredit);
        refreshAdapter();

        // Lưu lịch sử
        History hs = new History(mainUser.getId(), "Credit Received.(" + tempCredit.getAmount() + ")", getDateRealTime());
        mainUser.getHistory().push(hs);
        historyToDatabase(hs);

        Toast.makeText(getContext(), "Credit Received!", Toast.LENGTH_LONG).show();
    }

    private void updateBankAccount(BankAccount bankAc) {
        ParseQuery<ParseObject> query = ParseQuery.getQuery("BankAccount");
        query.whereEqualTo("accountNo", bankAc.getAccountno());
        query.findInBackground((objects, e) -> {
            if (e == null && !objects.isEmpty()) {
                for (ParseObject object : objects) {
                    object.deleteInBackground();
                }
            }
            accountsToDatabase(bankAc);
        });
    }

    private void accountsToDatabase(BankAccount bankAc) {
        ParseObject object = new ParseObject("BankAccount");
        object.put("accountNo", bankAc.getAccountno());
        object.put("userId", mainUser.getId());
        object.put("cash", bankAc.getCash());

        object.saveInBackground();
    }

    private void creditToDatabase(Credit credit) {
        ParseObject object = new ParseObject("Credit");
        object.put("username", mainUser.getId());
        object.put("amount", String.valueOf(credit.getAmount()));
        object.put("installment", String.valueOf(credit.getInstallment()));
        object.put("interestRate", String.valueOf(credit.getInterestRate()));
        object.put("payAmount", String.valueOf(credit.getPayAmount()));

        object.saveInBackground();
    }

    private void historyToDatabase(History history) {
        ParseObject object = new ParseObject("History");
        object.put("process", history.getProcess());
        object.put("userId", mainUser.getId());
        object.put("date", history.getDateDate());

        object.saveInBackground(e -> {
            if (e != null) {
                Toast.makeText(getContext(), e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private Date getDateRealTime() {
        return Calendar.getInstance().getTime();
    }
}
