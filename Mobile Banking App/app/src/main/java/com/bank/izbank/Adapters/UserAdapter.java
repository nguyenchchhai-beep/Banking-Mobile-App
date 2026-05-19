// UserAdapter.java
package com.bank.izbank.Adapters;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bank.izbank.R;
import com.bank.izbank.UserInfo.User;

import java.util.ArrayList;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.ViewHolder> {

    ArrayList<User> users;
    private OnItemClickListener listener;
    Activity context;
    public interface OnItemClickListener {
        void onItemClick(User user);
    }

    public UserAdapter(ArrayList<User> myMovieData, Activity activity, OnItemClickListener listener) {
        this.users = myMovieData;
        this.context = activity;
        this.listener = listener;
    }
    public UserAdapter(ArrayList<User> myMovieData, Activity activity) {
        this.users = myMovieData;
        this.context = activity;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater layoutInflater = LayoutInflater.from(parent.getContext());
        View view = layoutInflater.inflate(R.layout.user_admin_card_view, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final User account = users.get(position);
        holder.textviewmoney.setText(account.getName());
        holder.textviewbankno.setText(account.getId());

        Bitmap photo = account.getPhoto();
        if (photo != null) {
            holder.photo.setImageBitmap(photo);
        } else {
            holder.photo.setImageResource(R.drawable.icon_user);
        }

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onItemClick(account);  // Gọi listener truyền đối tượng user
                }

                AlertDialog.Builder buyCryptoPopup = new AlertDialog.Builder(context);
                        buyCryptoPopup.setTitle("USER INFO");

                        LayoutInflater inflater = context.getLayoutInflater();
                        View dialogView = inflater.inflate(R.layout.admin_screen_user_popup, null);
                        buyCryptoPopup.setView(dialogView);
                        TextView phone = dialogView.findViewById(R.id.text_view_phone_number);
                        TextView adres = dialogView.findViewById(R.id.text_view_adres);
                        TextView job = dialogView.findViewById(R.id.text_view_job);
                        TextView bankcount = dialogView.findViewById(R.id.text_view_bank_account_counter);
                        TextView creditcount = dialogView.findViewById(R.id.text_view_credit_card_counter);
                        TextView interestRate = dialogView.findViewById(R.id.text_view_interest_rate);

                        interestRate.setText("Interest Rate: " + account.getJob().getInterestRate() + "\n" + "Maximum Credit Amount: " + account.getJob().getMaxCreditAmount());
                        phone.setText("Phone: +" + account.getPhoneNumber());
                        adres.setText("Address: " + account.addressWrite());
                        job.setText("Profession: " + account.getJob().getName());
                        String tempStr = "Bank Accounts:\n";
                        if (account.getBankAccounts() != null) {
                            for (int i = 0; i < account.getBankAccounts().size(); i++) {
                                tempStr += account.getBankAccounts().get(i).getAccountno() + ": " + account.getBankAccounts().get(i).getCash() + "$";
                                if (account.getBankAccounts().size() - 1 != i) {
                                    tempStr += "\n";
                                }
                            }
                        } else {
                            tempStr += "No bank accounts";
                        }

                        String tempCC = "Credit Cards:\n";
                        if (account.getCreditcards() != null) {
                            for (int i = 0; i < account.getCreditcards().size(); i++) {
                                tempCC += account.getCreditcards().get(i).getCreditCardNo() + ": " + account.getCreditcards().get(i).getLimit() + "$";
                                if (account.getCreditcards().size() - 1 != i) {
                                    tempCC += "\n";
                                }
                            }
                        } else {
                            tempCC += "No credit cards";
                        }

                        bankcount.setText(tempStr);
                        creditcount.setText(tempCC);

                        buyCryptoPopup.setNegativeButton("EXIT", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                dialog.dismiss();
                            }
                        });
                        buyCryptoPopup.create().show();
                    }
                });
    }

    @Override
    public int getItemCount() {
        return users == null ? 0 : users.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        TextView textviewbankno;
        TextView textviewmoney;
        ImageView photo;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            textviewbankno = itemView.findViewById(R.id.text_view_bank_account_no);
            textviewmoney = itemView.findViewById(R.id.text_view_bank_account_money);
            photo = itemView.findViewById(R.id.bank_account_ImageView);
        }
    }
}