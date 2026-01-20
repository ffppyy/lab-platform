/**
 * 打雪仗游戏 WebSocket 客户端
 */
import { ElMessage } from 'element-plus'

export class SnowballWebSocket {
  constructor() {
    this.ws = null
    this.connected = false
    this.matching = false
    this.playing = false
    this.roomId = null
    this.playerSide = null
    this.opponent = null
    this.messageHandlers = new Map()
    this.reconnectAttempts = 0
    this.maxReconnectAttempts = 3
  }

  /**
   * 连接 WebSocket
   */
  connect(userInfo) {
    return new Promise((resolve, reject) => {
      try {
        // 根据当前环境决定 WebSocket 地址
        const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
        const host = window.location.host
        const wsUrl = `${protocol}//${host}/ws/snowball`

        this.ws = new WebSocket(wsUrl)

        this.ws.onopen = () => {
          console.log('WebSocket 连接成功')
          this.connected = true
          this.reconnectAttempts = 0
          resolve()
        }

        this.ws.onmessage = (event) => {
          try {
            const message = JSON.parse(event.data)
            console.log('收到消息:', message)
            this.handleMessage(message)
          } catch (e) {
            console.error('解析消息失败:', e)
          }
        }

        this.ws.onerror = (error) => {
          console.error('WebSocket 错误:', error)
          reject(error)
        }

        this.ws.onclose = () => {
          console.log('WebSocket 连接关闭')
          this.connected = false
          this.matching = false

          // 如果在游戏中断开，通知用户
          if (this.playing) {
            ElMessage.error('连接已断开')
            this.playing = false
            this.emit('disconnect')
          }
        }
      } catch (error) {
        reject(error)
      }
    })
  }

  /**
   * 发送消息
   */
  send(type, data = {}) {
    if (!this.ws || this.ws.readyState !== WebSocket.OPEN) {
      console.warn('WebSocket 未连接，无法发送消息')
      return false
    }

    const message = {
      type,
      userId: this.getUserId(),
      data
    }

    this.ws.send(JSON.stringify(message))
    return true
  }

  /**
   * 发起匹配
   */
  matchMake(userInfo) {
    this.matching = true

    const message = {
      type: 'MATCH_MAKE',
      userId: userInfo.id,
      nickname: userInfo.nickname || userInfo.username,
      avatar: userInfo.avatar
    }

    this.ws.send(JSON.stringify(message))
  }

  /**
   * 取消匹配
   */
  cancelMatch() {
    this.matching = false
    this.send('CANCEL_MATCH')
  }

  /**
   * 发送玩家移动
   */
  sendMove(x, y, direction) {
    this.send('PLAYER_MOVE', { x, y, direction })
  }

  /**
   * 发送蓄力状态
   */
  sendCharge(isCharging, chargeTime) {
    this.send('PLAYER_CHARGE', { isCharging, chargeTime })
  }

  /**
   * 发送投掷雪球
   */
  sendThrow(x, y, vx, vy, radius, damage) {
    this.send('PLAYER_THROW', {
      ballX: x,
      ballY: y,
      ballVx: vx,
      ballVy: vy,
      ballRadius: radius,
      ballDamage: damage
    })
  }

  /**
   * 发送被击中
   */
  sendHit(damage) {
    this.send('PLAYER_HIT', { damage })
  }

  /**
   * 发送游戏结束
   */
  sendGameOver(winner, playerHp, opponentHp) {
    this.playing = false
    this.send('GAME_OVER', { winner, playerHp, opponentHp })
  }

  /**
   * 获取统计数据
   */
  getStats() {
    this.send('GET_STATS')
  }

  /**
   * 断开连接
   */
  disconnect() {
    // 先取消匹配
    if (this.matching) {
      this.cancelMatch()
    }

    // 发送断开消息
    if (this.ws && this.ws.readyState === WebSocket.OPEN) {
      this.send('DISCONNECT')
    }

    // 关闭连接
    if (this.ws) {
      this.ws.onclose = null // 移除事件监听，防止触发 onclose 处理
      this.ws.close()
      this.ws = null
    }

    // 清理所有事件监听器
    this.removeAllListeners()

    // 重置所有状态
    this.connected = false
    this.matching = false
    this.playing = false
    this.roomId = null
    this.playerSide = null
    this.opponent = null
  }

  /**
   * 注册消息处理器
   */
  on(messageType, handler) {
    if (!this.messageHandlers.has(messageType)) {
      this.messageHandlers.set(messageType, [])
    }
    this.messageHandlers.get(messageType).push(handler)
  }

  /**
   * 取消消息处理器
   */
  off(messageType, handler) {
    if (this.messageHandlers.has(messageType)) {
      const handlers = this.messageHandlers.get(messageType)
      const index = handlers.indexOf(handler)
      if (index > -1) {
        handlers.splice(index, 1)
      }
    }
  }

  /**
   * 移除所有消息处理器
   */
  removeAllListeners() {
    this.messageHandlers.clear()
  }

  /**
   * 触发消息处理器
   */
  emit(messageType, data) {
    if (this.messageHandlers.has(messageType)) {
      this.messageHandlers.get(messageType).forEach(handler => {
        handler(data)
      })
    }
  }

  /**
   * 处理收到的消息
   */
  handleMessage(message) {
    const { type, opponent, yourSide, waiting } = message

    switch (type) {
      case 'MATCH_FOUND':
        if (waiting) {
          this.emit('matching', { waiting: true })
        } else if (opponent) {
          this.opponent = opponent
          this.playerSide = yourSide
          this.matching = false
          this.emit('matched', { opponent, yourSide })
        }
        break

      case 'GAME_START':
        this.playing = true
        this.emit('gameStart')
        break

      case 'OPPONENT_MOVE':
        this.emit('opponentMove', message)
        break

      case 'OPPONENT_CHARGE':
        this.emit('opponentCharge', message)
        break

      case 'OPPONENT_THROW':
        this.emit('opponentThrow', message)
        break

      case 'OPPONENT_HIT':
        this.emit('opponentHit', message)
        break

      case 'OPPONENT_DISCONNECT':
        ElMessage.warning('对手已断开连接')
        this.emit('opponentDisconnect')
        break

      case 'GAME_END':
        this.playing = false
        this.emit('gameEnd', message)
        break

      case 'ERROR':
        ElMessage.error(message.message || '操作失败')
        this.emit('error', message)
        break

      default:
        // 其他消息直接传递
        this.emit(type.toLowerCase(), message)
    }
  }

  /**
   * 获取当前用户ID (从 localStorage 的 userInfo)
   */
  getUserId() {
    const userStr = localStorage.getItem('userInfo')
    if (userStr) {
      try {
        const user = JSON.parse(userStr)
        return user.id
      } catch (e) {
        console.error('解析用户信息失败:', e)
      }
    }
    return null
  }

  /**
   * 重置状态
   */
  reset() {
    this.matching = false
    this.playing = false
    this.roomId = null
    this.playerSide = null
    this.opponent = null
  }
}

// 创建单例
export const snowballWS = new SnowballWebSocket()
