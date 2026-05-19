package com.bank.izbank.Adapters;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.bank.izbank.Credit.Credit;
import com.bank.izbank.Credit.CustomEventListener;
import com.bank.izbank.R;
import com.bank.izbank.Sign.SignIn;
import com.bank.izbank.UserInfo.BankAccount;
import com.parse.FindCallback;
import com.parse.ParseException;
import com.parse.ParseObject;
import com.parse.ParseQuery;
import com.parse.SaveCallback;

import java.util.ArrayList;
import java.util.List;

public class CreditAdapter extends RecyclerView.Adapter<CreditAdapter.CardViewObjectHolder> {

    private Context mContext;
    private List<Credit> list;
    private CustomEventListener listener;

    public void setListener(CustomEventListener listener){
        this.listener = listener;
    }

    public CreditAdapter(Context mContext, List<Credit> list) {
        this.mContext = mContext;
        this.list = list;
    }

    public class CardViewObjectHolder extends RecyclerView.ViewHolder{

        public TextView textViewInstallment;
        public TextView textViewInterestRate;
        public TextView textViewAmount;
        public Button buttonCreditPay;
        public CardView cardViewCredit;

        public CardViewObjectHolder(View view){
            super(view);
            textViewInstallment = view.findViewById(R.id.textView_installment);
            textViewInterestRate = view.findViewById(R.id.textView_interest_rate);
            textViewAmount = view.findViewById(R.id.textView_credit_amount);
            buttonCreditPay = view.findViewById(R.id.buttonCreditPay);
            cardViewCredit = view.findViewById(R.id.cardView_credit);
        }
    }

    @NonNull
    @Override
    public CreditAdapter.CardViewObjectHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.credit_cardview, parent, false);
        return new CreditAdapter.CardViewObjectHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull CreditAdapter.CardViewObjectHolder holder, int position) {
        Credit credit = list.get(position);

        holder.textViewInstallment.setText(String.valueOf(credit.getInstallment()) + " months");
        holder.textViewInterestRate.setText("%" + credit.getInterestRate());
        holder.textViewAmount.setText(credit.getPayAmount() + " TL");
        holder.cardViewCredit.setOnClickListener(view -> {
            if (listener != null) {
                int currentPosition = holder.getAdapterPosition();
                if (currentPosition != RecyclerView.NO_POSITION) {
                    Credit currentCredit = list.get(currentPosition);
                    listener.MyEventListener();
                    payCredit(currentCredit);  // KHÔNG truyền position nữa
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }
    private List<BankAccount> cachedAccounts = new ArrayList<>();

    public void payCredit(Credit tempCredit) {
        List<BankAccount> availableAccounts = new ArrayList<>();
        for (BankAccount ba : SignIn.mainUser.getBankAccounts()) {
            if (ba.getCash() >= tempCredit.getPayAmount()) {
                availableAccounts.add(ba);
            }
        }

        if (availableAccounts.isEmpty()) {
            Toast.makeText(mContext, "No account has enough balance.", Toast.LENGTH_LONG).show();
            return;
        }

        String[] accountOptions = new String[availableAccounts.size()];
        for (int i = 0; i < availableAccounts.size(); i++) {
            BankAccount acc = availableAccounts.get(i);
            accountOptions[i] = "Account No: " + acc.getAccountno() + " - " + acc.getCash() + " TL";
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(mContext);
        builder.setTitle("Choose Account to Pay Credit");
        builder.setItems(accountOptions, (dialog, which) -> {
            if (which < 0 || which >= availableAccounts.size()) {
                Toast.makeText(mContext, "Invalid selection", Toast.LENGTH_SHORT).show();
                return;
            }

            BankAccount selectedAccount = availableAccounts.get(which);
            selectedAccount.setCash(selectedAccount.getCash() - tempCredit.getPayAmount());
            updateBankAccount(selectedAccount);
            deleteCreditFromDatabase(tempCredit);

            // Cập nhật dữ liệu gốc và adapter list
            SignIn.mainUser.getCredits().remove(tempCredit);  // nếu có
            int index = list.indexOf(tempCredit);
            if (index != -1) {
                list.remove(index);
                notifyItemRemoved(index);
            }

            Toast.makeText(mContext, "Credit Paid Successfully", Toast.LENGTH_LONG).show();

            // Nếu cần reload từ server/database thì gọi lại hàm load ở đây
            // loadCreditsFromServer();
        });

        builder.show();
    }







    public void deleteCreditFromDatabase(Credit tempCredit) {
        String payAmount = String.valueOf(tempCredit.getPayAmount());
        String installment = String.valueOf(tempCredit.getInstallment());
        String interestRate = String.valueOf(tempCredit.getInterestRate());
        String amount = String.valueOf(tempCredit.getAmount());

        ParseQuery<ParseObject> queryDel2 = ParseQuery.getQuery("Credit");
        queryDel2.whereEqualTo("username", SignIn.mainUser.getId());
        queryDel2.findInBackground(new FindCallback<ParseObject>() {
            @Override
            public void done(List<ParseObject> objects, ParseException e) {
                if (e != null) {
                    e.printStackTrace();
                } else {
                    if (objects.size() > 0) {
                        for (ParseObject object : objects) {
                            if (object.getString("amount").equals(amount)
                                    && object.getString("installment").equals(installment)
                                    && object.getString("interestRate").equals(interestRate)
                                    && object.getString("payAmount").equals(payAmount)) {
                                object.deleteInBackground();
                            }
                        }
                    }
                }
            }
        });
    }

    public void updateBankAccount(BankAccount bankac) {
        ParseQuery<ParseObject> queryBankAccount = ParseQuery.getQuery("BankAccount");
        queryBankAccount.whereEqualTo("accountNo", bankac.getAccountno());
        queryBankAccount.findInBackground(new FindCallback<ParseObject>() {
            @Override
            public void done(List<ParseObject> objects, ParseException e) {
                if (e != null) {
                    e.printStackTrace();
                } else {
                    if (objects.size() > 0) {
                        for (ParseObject object : objects) {
                            object.deleteInBackground();
                            accountsToDatabase(bankac);
                        }
                    }
                }
            }
        });
    }

    public void accountsToDatabase(BankAccount bankAc) {
        ParseObject object = new ParseObject("BankAccount");
        object.put("accountNo", bankAc.getAccountno());
        object.put("userId", SignIn.mainUser.getId());
        object.put("cash", bankAc.getCash());
        object.saveInBackground(new SaveCallback() {
            @Override
            public void done(ParseException e) {
                // optional
            }
        });
    }
}
