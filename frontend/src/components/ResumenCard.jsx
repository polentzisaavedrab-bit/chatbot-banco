/** Tabla con el resumen de la solicitud (simulación del crédito, inversión, etc.). */
export default function ResumenCard({ resumen }) {
  return (
    <div className="resumen-card">
      <h3>{resumen.titulo}</h3>
      <table>
        <tbody>
          {resumen.lineas.map((l) => (
            <tr key={l.etiqueta}>
              <th scope="row">{l.etiqueta}</th>
              <td>{l.valor}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
