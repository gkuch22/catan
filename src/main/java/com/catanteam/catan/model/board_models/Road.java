package com.catanteam.catan.model.board_models;

import com.catanteam.catan.model.game_models.Player;
import lombok.Data;

@Data
public class Road {
  private final int row;
  private final int col;
  private final Player owner;
}
