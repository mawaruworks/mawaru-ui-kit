// 生成ファイル。直接編集せず tokens/tokens.json を編集して node scripts/build-tokens.mjs を実行する。
export const motion = {
  "spatial": {
    "fast": {
      "damping": 0.9,
      "stiffness": 1400
    },
    "default": {
      "damping": 0.9,
      "stiffness": 700
    },
    "slow": {
      "damping": 0.9,
      "stiffness": 300
    }
  },
  "effects": {
    "fast": {
      "damping": 1,
      "stiffness": 3800
    },
    "default": {
      "damping": 1,
      "stiffness": 1600
    },
    "slow": {
      "damping": 1,
      "stiffness": 800
    }
  },
  "settle": {
    "sheet": {
      "damping": 1,
      "stiffness": 400
    }
  }
};
