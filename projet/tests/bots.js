const mineflayer = require('mineflayer')
const [port, version] = process.argv.slice(2)
const bots = []
function add(i) {
  const bot = mineflayer.createBot({ host: '127.0.0.1', port: Number(port), username: `Bot${i}`, version, auth: 'offline', viewDistance: 'tiny' })
  bot.once('spawn', () => {
    console.log('in', i)
    bot.timer = setInterval(() => {
      bot.look(Math.random() * 6.28, 0)
      bot.setControlState('forward', Math.random() < 0.6)
      bot.setControlState('jump', Math.random() < 0.3)
    }, 1500)
  })
  bot.on('kicked', reason => console.log('kicked', i, JSON.stringify(reason)))
  bot.on('error', error => console.log('error', i, error.message))
  bot.on('end', () => clearInterval(bot.timer))
  bots.push(bot)
}
process.stdin.on('data', data => {
  const wanted = Number(data.toString().trim().split('\n').pop())
  const next = () => { if (bots.length < wanted) { add(bots.length); setTimeout(next, 150) } }
  next()
})
process.stdin.on('end', () => process.exit(0))
