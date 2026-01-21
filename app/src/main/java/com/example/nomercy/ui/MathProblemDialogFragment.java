package com.example.nomercy.ui;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.util.Pair;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import android.content.DialogInterface;

import com.example.nomercy.R;
import com.example.nomercy.util.MathProblemGenerator;

public class MathProblemDialogFragment extends DialogFragment {

    public interface MathProblemListener {
        void onProblemsSolved();
        void onDialogDismissed();
    }

    private static final long TIMEOUT_MILLIS = 60000; // 1 минута

    private TextView problemCounterText;
    private ProgressBar timeoutProgressBar;
    private TextView problemText;
    private TextView answerInput;
    private CountDownTimer countDownTimer;
    private MathProblemListener listener;
    
    private String currentExpression;
    private int correctAnswer;
    private int currentProblemNumber;
    private int totalProblems;
    private boolean problemsSolved = false;

    public static MathProblemDialogFragment newInstance(String expression, int answer, int current, int total) {
        MathProblemDialogFragment fragment = new MathProblemDialogFragment();
        Bundle args = new Bundle();
        args.putString("expression", expression);
        args.putInt("answer", answer);
        args.putInt("current", current);
        args.putInt("total", total);
        fragment.setArguments(args);
        return fragment;
    }
    
    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        try {
            listener = (MathProblemListener) context;
        } catch (ClassCastException e) {
            throw new ClassCastException(context.toString() + " must implement MathProblemListener");
        }
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        super.onDismiss(dialog);
        if (listener != null && !problemsSolved) {
            listener.onDialogDismissed();
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(DialogFragment.STYLE_NO_FRAME, R.style.Theme_Nomercy_Fullscreen);
        if (getArguments() != null) {
            currentExpression = getArguments().getString("expression");
            correctAnswer = getArguments().getInt("answer");
            currentProblemNumber = getArguments().getInt("current");
            totalProblems = getArguments().getInt("total");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_math_problem, container, false);

        problemCounterText = view.findViewById(R.id.problem_counter);
        timeoutProgressBar = view.findViewById(R.id.timeout_progress_bar);
        problemText = view.findViewById(R.id.problem_text);
        answerInput = view.findViewById(R.id.answer_input);

        problemCounterText.setText(currentProblemNumber + "/" + totalProblems);
        problemText.setText(currentExpression);
        
        setupKeypad(view);
        startTimer();

        return view;
    }
    
    private void setupKeypad(View view) {
        View.OnClickListener numberListener = v -> {
            Button b = (Button) v;
            answerInput.append(b.getText().toString());
            resetTimer();
        };

        view.findViewById(R.id.button_0).setOnClickListener(numberListener);
        view.findViewById(R.id.button_1).setOnClickListener(numberListener);
        view.findViewById(R.id.button_2).setOnClickListener(numberListener);
        view.findViewById(R.id.button_3).setOnClickListener(numberListener);
        view.findViewById(R.id.button_4).setOnClickListener(numberListener);
        view.findViewById(R.id.button_5).setOnClickListener(numberListener);
        view.findViewById(R.id.button_6).setOnClickListener(numberListener);
        view.findViewById(R.id.button_7).setOnClickListener(numberListener);
        view.findViewById(R.id.button_8).setOnClickListener(numberListener);
        view.findViewById(R.id.button_9).setOnClickListener(numberListener);
        
        ImageButton backspaceButton = view.findViewById(R.id.button_backspace);
        backspaceButton.setOnClickListener(v -> {
            String currentText = answerInput.getText().toString();
            if (!currentText.isEmpty()) {
                answerInput.setText(currentText.substring(0, currentText.length() - 1));
            }
            resetTimer();
        });
        
        Button confirmButton = view.findViewById(R.id.button_confirm);
        confirmButton.setOnClickListener(v -> checkAnswer());
    }

    private void startTimer() {
        countDownTimer = new CountDownTimer(TIMEOUT_MILLIS, 50) {
            @Override
            public void onTick(long millisUntilFinished) {
                int progress = (int) (((double) millisUntilFinished / TIMEOUT_MILLIS) * 100);
                timeoutProgressBar.setProgress(progress);
            }

            @Override
            public void onFinish() {
                Toast.makeText(getContext(), "Время вышло! Будильник снова зазвонит.", Toast.LENGTH_SHORT).show();
                // listener.onDialogDismissed() будет вызван через onDismiss
                dismiss();
            }
        }.start();
    }
    
    private void resetTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        startTimer();
    }

    private void checkAnswer() {
        String answerStr = answerInput.getText().toString();
        if (answerStr.isEmpty()) {
            Toast.makeText(getContext(), "Введите ответ", Toast.LENGTH_SHORT).show();
            return;
        }
        
        try {
            int userAnswer = Integer.parseInt(answerStr);
            if (userAnswer == correctAnswer) {
                if (currentProblemNumber >= totalProblems) {
                    // Все задачи решены
                    problemsSolved = true;
                    listener.onProblemsSolved();
                    dismiss();
                } else {
                    // Следующая задача
                    generateNewProblem();
                }
            } else {
                Toast.makeText(getContext(), "Неверный ответ!", Toast.LENGTH_SHORT).show();
                answerInput.setText("");
            }
        } catch (NumberFormatException e) {
            Toast.makeText(getContext(), "Неверный формат числа", Toast.LENGTH_SHORT).show();
            answerInput.setText("");
        }
    }
    
    private void generateNewProblem() {
        currentProblemNumber++;
        problemCounterText.setText(currentProblemNumber + "/" + totalProblems);
        answerInput.setText("");

        SharedPreferences prefs = requireContext().getSharedPreferences("nomercy_prefs", Context.MODE_PRIVATE);
        String problemType = prefs.getString("problem_type", "MATH_EXPRESSION");
        
        if ("MATH_EXPRESSION".equals(problemType)) {
            String difficultyStr = prefs.getString("math_difficulty", "VERY_EASY");
            MathProblemGenerator.MathDifficulty difficulty = MathProblemGenerator.MathDifficulty.valueOf(difficultyStr);
            Pair<String, Integer> problem = MathProblemGenerator.generateMathExpression(difficulty);
            currentExpression = problem.first;
            correctAnswer = problem.second;
        } else {
            // Генерируем уравнение
            String difficultyStr = prefs.getString("equation_difficulty", "SIMPLE");
            MathProblemGenerator.EquationDifficulty difficulty = MathProblemGenerator.EquationDifficulty.valueOf(difficultyStr);
            Pair<String, Pair<Integer, Integer>> equation = MathProblemGenerator.generateEquation(difficulty);
            // Используем x как ответ, добавляем подсказку
            currentExpression = equation.first + "\nx = ?";
            correctAnswer = equation.second.first;
        }
        problemText.setText(currentExpression);
        resetTimer();
    }
    
    @Override
    public void onStop() {
        super.onStop();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}
