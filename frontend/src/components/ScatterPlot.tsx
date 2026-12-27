import { Chart, LinearScale, PointElement, Tooltip } from "chart.js"
import { Scatter } from "react-chartjs-2"
import type { Car } from "../api"

Chart.register(LinearScale, PointElement, Tooltip)

const thousands = (value: number | string) => `${(Number(value) / 1000).toLocaleString()}k`
const title = (text: string) => ({ display: true, text, font: { size: 16, family: "Oswald" }, padding: 8 })

export default function ScatterPlot({ cars }: { cars: Car[] }) {
  return (
    <Scatter
      role="img"
      aria-label="Price compared with miles for each car"
      data={{
        datasets: [{ data: cars.map(car => ({ x: car.miles, y: car.price })), backgroundColor: "#007bff", pointRadius: 5 }]
      }}
      options={{
        plugins: {
          tooltip: {
            callbacks: {
              label: ({ dataIndex }) => {
                const car = cars[dataIndex]
                return `${car.description}: ${car.miles.toLocaleString()} miles, $${car.price.toLocaleString()}`
              }
            }
          }
        },
        scales: {
          x: { title: title("Miles"), grid: { display: false }, ticks: { callback: thousands } },
          y: { title: title("Price"), grid: { display: false }, ticks: { callback: value => `$${thousands(value)}` } }
        }
      }}
    />
  )
}
