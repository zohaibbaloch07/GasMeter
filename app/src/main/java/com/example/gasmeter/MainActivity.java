package com.example.gasmeter;

import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private ImageView imgPreview;
    private TextView txtPhotoDetail, txtResult;
    private EditText edtCurrentReading, edtPrevReading, edtDaysPassed, edtRatePerUnit;
    private boolean photoSelected = false;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    imgPreview.setImageURI(uri);
                    photoSelected = true;
                    updateAutoCalculation(false);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        imgPreview = findViewById(R.id.imgPreview);
        txtPhotoDetail = findViewById(R.id.txtPhotoDetail);
        txtResult = findViewById(R.id.txtResult);

        edtCurrentReading = findViewById(R.id.edtCurrentReading);
        edtPrevReading = findViewById(R.id.edtPrevReading);
        edtDaysPassed = findViewById(R.id.edtDaysPassed);
        edtRatePerUnit = findViewById(R.id.edtRatePerUnit);

        Button btnPickPhoto = findViewById(R.id.btnPickPhoto);
        Button btnCalculate = findViewById(R.id.btnCalculate);

        btnPickPhoto.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        btnCalculate.setOnClickListener(v -> updateAutoCalculation(true));

        TextWatcher autoWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateAutoCalculation(false);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };

        edtCurrentReading.addTextChangedListener(autoWatcher);
        edtPrevReading.addTextChangedListener(autoWatcher);
        edtDaysPassed.addTextChangedListener(autoWatcher);
        edtRatePerUnit.addTextChangedListener(autoWatcher);
    }

    private void updateAutoCalculation(boolean showToastOnError) {
        String currStr = edtCurrentReading.getText().toString().trim();
        String prevStr = edtPrevReading.getText().toString().trim();
        String daysStr = edtDaysPassed.getText().toString().trim();
        String rateStr = edtRatePerUnit.getText().toString().trim();

        if (currStr.isEmpty() || prevStr.isEmpty() || daysStr.isEmpty() || rateStr.isEmpty()) {
            if (photoSelected) {
                txtPhotoDetail.setText("Meter photo attached. Current reading, previous reading, days aur rate enter karein—detail yahan automatic aayegi.");
            }
            return;
        }

        try {
            double curr = Double.parseDouble(currStr);
            double prev = Double.parseDouble(prevStr);
            int days = Integer.parseInt(daysStr);
            double rate = Double.parseDouble(rateStr);

            if (days <= 0 || days > 31) {
                if (showToastOnError) {
                    Toast.makeText(this, "Days 1 se 31 ke darmiyan rakhein", Toast.LENGTH_SHORT).show();
                }
                return;
            }

            BillCalculator.Result res = BillCalculator.calculate(curr, prev, days, rate);

            String detailText = String.format(
                    Locale.getDefault(),
                    "Meter Detail (%s):\nCurrent: %.3f | Prev: %.3f | Days: %d\nUsed Units: %.3f | Daily Avg: %.3f\nMonthly Est. Units: %.2f\nEstimated Monthly Bill: Rs. %.0f",
                    photoSelected ? "Photo Attached" : "Manual Entry",
                    curr,
                    prev,
                    days,
                    res.usedUnits,
                    res.dailyAverage,
                    res.projectedMonthlyUnits,
                    res.estimatedBill
            );

            txtPhotoDetail.setText(detailText);
            txtResult.setText(detailText);

        } catch (NumberFormatException e) {
            if (showToastOnError) {
                Toast.makeText(this, "Sab fields mein sahi numbers likhein", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
