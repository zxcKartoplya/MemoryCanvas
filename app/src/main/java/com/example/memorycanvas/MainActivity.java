package com.example.memorycanvas;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private static final String GAME_KEY = "game";

    private TilesView board;
    private TextView progress;
    private View victory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        board = findViewById(R.id.view);
        progress = findViewById(R.id.progress);
        victory = findViewById(R.id.victory);

        if (savedInstanceState != null) {
            Bundle game = savedInstanceState.getBundle(GAME_KEY);
            if (game != null) {
                board.restoreGame(game);
            }
        }
        board.setProgressListener(this::showProgress);
        findViewById(R.id.restart).setOnClickListener(view -> board.newGame());
    }

    private void showProgress(int pairs, boolean won) {
        progress.setText(getString(R.string.progress, pairs, MemoryGame.PAIRS));
        board.setVisibility(won ? View.INVISIBLE : View.VISIBLE);
        victory.setVisibility(won ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putBundle(GAME_KEY, board.saveGame());
        super.onSaveInstanceState(state);
    }
}
